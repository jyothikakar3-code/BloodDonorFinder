package com.example.blooddonorfinder.service;

import com.example.blooddonorfinder.dto.DonationCreateRequest;
import com.example.blooddonorfinder.dto.DonationResponse;
import com.example.blooddonorfinder.entity.BloodRequest;
import com.example.blooddonorfinder.entity.Donation;
import com.example.blooddonorfinder.entity.Donor;
import com.example.blooddonorfinder.entity.Hospital;
import com.example.blooddonorfinder.entity.ResponseStatus;
import com.example.blooddonorfinder.entity.User;
import com.example.blooddonorfinder.entity.UserRole;
import com.example.blooddonorfinder.exception.InvalidOperationException;
import com.example.blooddonorfinder.exception.ResourceNotFoundException;
import com.example.blooddonorfinder.repository.BloodRequestRepository;
import com.example.blooddonorfinder.repository.DonationRepository;
import com.example.blooddonorfinder.repository.DonorRepository;
import com.example.blooddonorfinder.repository.HospitalRepository;
import com.example.blooddonorfinder.repository.RequestResponseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.prepost.PreAuthorize;

import java.time.LocalDate;
import java.util.List;

@Service
public class DonationService {

    private final DonationRepository donationRepository;
    private final DonorRepository donorRepository;
    private final BloodRequestRepository bloodRequestRepository;
    private final HospitalRepository hospitalRepository;
    private final CurrentUserService currentUserService;
    private final RequestResponseRepository responseRepository;

    public DonationService(DonationRepository donationRepository,
                           DonorRepository donorRepository,
                           BloodRequestRepository bloodRequestRepository,
                           HospitalRepository hospitalRepository,
                           CurrentUserService currentUserService,
                           RequestResponseRepository responseRepository) {
        this.donationRepository = donationRepository;
        this.donorRepository = donorRepository;
        this.bloodRequestRepository = bloodRequestRepository;
        this.hospitalRepository = hospitalRepository;
        this.currentUserService = currentUserService;
        this.responseRepository = responseRepository;
    }

    @Transactional
    @PreAuthorize("hasAnyRole('HOSPITAL_STAFF','ADMIN')")
    public DonationResponse record(DonationCreateRequest request) {
        if (request == null || request.donorId() == null || request.donationDate() == null) {
            throw new InvalidOperationException("Donor and donation date are required");
        }
        if (request.unitsDonated() <= 0) {
            throw new InvalidOperationException("Units donated must be positive");
        }
        if (request.donationDate().isAfter(LocalDate.now())) {
            throw new InvalidOperationException("Donation date cannot be in the future");
        }
        User recorder = currentUserService.requireCurrentUser();
        Donor donor = donorRepository.findById(request.donorId())
            .orElseThrow(() -> new ResourceNotFoundException("Donor", request.donorId()));
        BloodRequest bloodRequest = findRequestForUpdate(request.bloodRequestId());
        Hospital hospital = resolveRecordingHospital(request.hospitalId(), bloodRequest, recorder);
        if (bloodRequest == null) {
            throw new InvalidOperationException("A blood request is required when recording a completed donation");
        }
        if (bloodRequest.getHospital() == null || !java.util.Objects.equals(bloodRequest.getHospital().getId(), hospital.getId())) {
            throw new InvalidOperationException("Donation must be recorded for the blood request's hospital");
        }
        if (!responseRepository.existsByBloodRequestIdAndDonorIdAndStatus(bloodRequest.getId(), donor.getId(), ResponseStatus.ACCEPTED)) {
            throw new InvalidOperationException("Only a donor with an accepted response may have a completed donation recorded");
        }
        if (donationRepository.existsByDonorIdAndBloodRequestId(donor.getId(), bloodRequest.getId())) {
            throw new InvalidOperationException("A completed donation is already recorded for this donor and request");
        }
        Donation donation = donationRepository.save(new Donation(
            donor, bloodRequest, hospital, request.donationDate(), request.unitsDonated(), request.notes(), recorder));

        if (donor.getLastDonationDate() == null
            || donor.getLastDonationDate().isBefore(request.donationDate())) {
            donor.setLastDonationDate(request.donationDate());
            donorRepository.save(donor);
        }
        return toResponse(donation);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("@authorizationService.isDonorOwnerOrAdmin(#donorId, authentication)")
    public List<DonationResponse> history(Long donorId) {
        if (donorId == null) {
            throw new InvalidOperationException("Donor id is required");
        }
        if (!donorRepository.existsById(donorId)) {
            throw new ResourceNotFoundException("Donor", donorId);
        }
        return donationRepository.findByDonorIdOrderByDonationDateDesc(donorId)
            .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    @PreAuthorize("isAuthenticated()")
    public List<DonationResponse> historyForCurrentDonor() {
        Donor donor = donorRepository.findByUserId(currentUserService.requireCurrentUser().getId())
            .orElseThrow(() -> new InvalidOperationException("Create a donor profile before viewing donation history"));
        return donationRepository.findByDonorIdOrderByDonationDateDesc(donor.getId())
            .stream().map(this::toResponse).toList();
    }

    private BloodRequest findRequestForUpdate(Long requestId) {
        if (requestId == null) {
            return null;
        }
        return bloodRequestRepository.findByIdForUpdate(requestId)
            .orElseThrow(() -> new ResourceNotFoundException("Blood request", requestId));
    }

    private Hospital resolveRecordingHospital(Long requestedHospitalId, BloodRequest bloodRequest, User recorder) {
        if (recorder.getRole() == UserRole.HOSPITAL_STAFF) {
            if (recorder.getHospital() == null) throw new InvalidOperationException("Hospital staff must be assigned to an active hospital");
            if (!recorder.getHospital().isActive()) throw new InvalidOperationException("Assigned hospital is inactive");
            if (requestedHospitalId != null && !requestedHospitalId.equals(recorder.getHospital().getId())) throw new InvalidOperationException("Hospital staff may only record donations for their assigned hospital");
            return recorder.getHospital();
        }
        if (requestedHospitalId != null) return findHospital(requestedHospitalId);
        if (bloodRequest != null && bloodRequest.getHospital() != null) return bloodRequest.getHospital();
        throw new InvalidOperationException("Hospital is required when an administrator records a donation");
    }

    private Hospital findHospital(Long hospitalId) {
        if (hospitalId == null) {
            return null;
        }
        return hospitalRepository.findById(hospitalId)
            .orElseThrow(() -> new ResourceNotFoundException("Hospital", hospitalId));
    }

    private DonationResponse toResponse(Donation donation) {
        return new DonationResponse(
            donation.getId(), donation.getDonor().getId(),
            donation.getBloodRequest() == null ? null : donation.getBloodRequest().getId(),
            donation.getHospital() == null ? null : donation.getHospital().getId(),
            donation.getDonationDate(), donation.getUnitsDonated(), donation.getNotes());
    }
}
