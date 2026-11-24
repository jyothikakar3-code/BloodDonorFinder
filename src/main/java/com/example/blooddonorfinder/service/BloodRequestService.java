package com.example.blooddonorfinder.service;

import com.example.blooddonorfinder.dto.BloodRequestCreateRequest;
import com.example.blooddonorfinder.dto.BloodRequestResponse;
import com.example.blooddonorfinder.dto.BloodRequestUpdateRequest;
import com.example.blooddonorfinder.dto.AvailableBloodRequestResponse;
import com.example.blooddonorfinder.entity.BloodRequest;
import com.example.blooddonorfinder.entity.Hospital;
import com.example.blooddonorfinder.entity.RequestStatus;
import com.example.blooddonorfinder.entity.User;
import com.example.blooddonorfinder.exception.InvalidOperationException;
import com.example.blooddonorfinder.exception.ResourceNotFoundException;
import com.example.blooddonorfinder.repository.BloodRequestRepository;
import com.example.blooddonorfinder.repository.HospitalRepository;
import com.example.blooddonorfinder.repository.DonorRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.List;

@Service
public class BloodRequestService {

    private final BloodRequestRepository bloodRequestRepository;
    private final HospitalRepository hospitalRepository;
    private final DonorRepository donorRepository;
    private final CurrentUserService currentUserService;

    public BloodRequestService(BloodRequestRepository bloodRequestRepository,
                                HospitalRepository hospitalRepository,
                                DonorRepository donorRepository,
                                CurrentUserService currentUserService) {
        this.bloodRequestRepository = bloodRequestRepository;
        this.hospitalRepository = hospitalRepository;
        this.donorRepository = donorRepository;
        this.currentUserService = currentUserService;
    }

    @Transactional
    @PreAuthorize("@authorizationService.mayCreateRequestForHospital(#request.hospitalId(), authentication)")
    public BloodRequestResponse create(BloodRequestCreateRequest request) {
        requireUnits(request == null ? 0 : request.unitsRequired());
        if (request == null || request.bloodGroup() == null
            || request.urgency() == null) {
            throw new InvalidOperationException("Blood group and urgency are required");
        }
        User requester = currentUserService.requireCurrentUser();
        Hospital hospital = findHospital(request.hospitalId());
        return toResponse(bloodRequestRepository.save(new BloodRequest(
            requester, hospital, request.bloodGroup(), request.unitsRequired(), request.urgency(),
            request.description(), request.neededBy())));
    }

    @Transactional
    @PreAuthorize("@authorizationService.isRequestOwnerAdminOrAssignedHospitalStaff(#requestId, authentication)")
    public BloodRequestResponse update(Long requestId, BloodRequestUpdateRequest request) {
        if (request == null || request.bloodGroup() == null || request.urgency() == null) {
            throw new InvalidOperationException("Blood group and urgency are required");
        }
        requireUnits(request.unitsRequired());
        BloodRequest bloodRequest = getEntity(requestId);
        ensureEditable(bloodRequest);
        bloodRequest.setHospital(findHospital(request.hospitalId()));
        bloodRequest.setBloodGroup(request.bloodGroup());
        bloodRequest.setUnitsRequired(request.unitsRequired());
        bloodRequest.setUrgency(request.urgency());
        bloodRequest.setDescription(request.description());
        bloodRequest.setNeededBy(request.neededBy());
        return toResponse(bloodRequestRepository.save(bloodRequest));
    }

    @Transactional
    @PreAuthorize("@authorizationService.isRequestOwnerAdminOrAssignedHospitalStaff(#requestId, authentication)")
    public BloodRequestResponse cancel(Long requestId) {
        BloodRequest bloodRequest = getEntity(requestId);
        ensureEditable(bloodRequest);
        bloodRequest.setStatus(RequestStatus.CANCELLED);
        return toResponse(bloodRequestRepository.save(bloodRequest));
    }

    @Transactional(readOnly = true)
    @PreAuthorize("@authorizationService.isRequestOwnerAdminOrAssignedHospitalStaff(#requestId, authentication)")
    public BloodRequestResponse get(Long requestId) {
        return toResponse(getEntity(requestId));
    }

    @Transactional(readOnly = true)
    @PreAuthorize("isAuthenticated()")
    public List<BloodRequestResponse> findForCurrentUser() {
        return bloodRequestRepository.findByRequesterId(currentUserService.requireCurrentUser().getId())
            .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    @PreAuthorize("isAuthenticated()")
    public List<AvailableBloodRequestResponse> findAvailableForCurrentDonor() {
        if (donorRepository.findByUserId(currentUserService.requireCurrentUser().getId()).isEmpty()) {
            throw new InvalidOperationException("Create a donor profile before viewing donor requests");
        }
        return java.util.stream.Stream.concat(
                bloodRequestRepository.findByStatus(RequestStatus.OPEN).stream(),
                bloodRequestRepository.findByStatus(RequestStatus.PARTIALLY_FULFILLED).stream())
            .map(this::toAvailableResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('ADMIN')")
    public List<BloodRequestResponse> findByStatus(RequestStatus status) {
        if (status == null) {
            throw new InvalidOperationException("Request status is required");
        }
        return bloodRequestRepository.findByStatus(status).stream().map(this::toResponse).toList();
    }

    private BloodRequest getEntity(Long requestId) {
        if (requestId == null) {
            throw new InvalidOperationException("Blood request id is required");
        }
        return bloodRequestRepository.findById(requestId)
            .orElseThrow(() -> new ResourceNotFoundException("Blood request", requestId));
    }

    private Hospital findHospital(Long hospitalId) {
        if (hospitalId == null) {
            return null;
        }
        return hospitalRepository.findById(hospitalId)
            .orElseThrow(() -> new ResourceNotFoundException("Hospital", hospitalId));
    }

    private void ensureEditable(BloodRequest request) {
        if (request.getStatus() != RequestStatus.OPEN
            && request.getStatus() != RequestStatus.PARTIALLY_FULFILLED) {
            throw new InvalidOperationException("Only open or partially fulfilled requests can be changed");
        }
    }

    private void requireUnits(int units) {
        if (units <= 0) {
            throw new InvalidOperationException("Units required must be positive");
        }
    }

    private BloodRequestResponse toResponse(BloodRequest request) {
        return new BloodRequestResponse(
            request.getId(),
            request.getRequester().getId(),
            request.getHospital() == null ? null : request.getHospital().getId(),
            request.getBloodGroup(),
            request.getUnitsRequired(),
            request.getUrgency(),
            request.getStatus(),
            request.getDescription(),
            request.getNeededBy(),
            request.getCreatedAt());
    }

    private AvailableBloodRequestResponse toAvailableResponse(BloodRequest request) {
        return new AvailableBloodRequestResponse(request.getId(), request.getBloodGroup(), request.getUnitsRequired(),
            request.getUrgency(), request.getStatus(), request.getDescription(), request.getNeededBy(), request.getCreatedAt());
    }
}
