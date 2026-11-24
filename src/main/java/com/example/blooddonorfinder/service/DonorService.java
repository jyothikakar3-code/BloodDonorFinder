package com.example.blooddonorfinder.service;

import com.example.blooddonorfinder.dto.DonorAvailabilityRequest;
import com.example.blooddonorfinder.dto.DonorProfileCreateRequest;
import com.example.blooddonorfinder.dto.DonorProfileResponse;
import com.example.blooddonorfinder.dto.DonorProfileUpdateRequest;
import com.example.blooddonorfinder.entity.Donor;
import com.example.blooddonorfinder.entity.User;
import com.example.blooddonorfinder.exception.DuplicateResourceException;
import com.example.blooddonorfinder.exception.InvalidOperationException;
import com.example.blooddonorfinder.exception.ResourceNotFoundException;
import com.example.blooddonorfinder.repository.DonorRepository;
import com.example.blooddonorfinder.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.Optional;

@Service
public class DonorService {

    private final DonorRepository donorRepository;
    private final UserRepository userRepository;
    private final CurrentUserService currentUserService;

    public DonorService(DonorRepository donorRepository, UserRepository userRepository,
                        CurrentUserService currentUserService) {
        this.donorRepository = donorRepository;
        this.userRepository = userRepository;
        this.currentUserService = currentUserService;
    }

    @Transactional
    @PreAuthorize("isAuthenticated()")
    public DonorProfileResponse createProfile(DonorProfileCreateRequest request) {
        requireRequest(request);
        User user = currentUserService.requireCurrentUser();
        if (donorRepository.existsByUserId(user.getId())) {
            throw new DuplicateResourceException("This account already has a donor profile");
        }
        Donor donor = donorRepository.save(new Donor(user, request.bloodGroup(), request.city()));
        return toProfileResponse(donor);
    }

    @Transactional
    @PreAuthorize("@authorizationService.isDonorOwnerOrAdmin(#donorId, authentication)")
    public DonorProfileResponse updateProfile(Long donorId, DonorProfileUpdateRequest request) {
        requireRequest(request);
        Donor donor = getDonor(donorId);
        User user = donor.getUser();

        userRepository.findByEmail(request.email()).ifPresent(existing -> {
            if (!existing.getId().equals(user.getId())) {
                throw new DuplicateResourceException("A user with email already exists: " + request.email());
            }
        });

        user.setFullName(request.fullName());
        user.setEmail(request.email());
        user.setPhone(request.phone());
        donor.setBloodGroup(request.bloodGroup());
        donor.setCity(request.city());
        return toProfileResponse(donorRepository.save(donor));
    }

    @Transactional
    @PreAuthorize("@authorizationService.isDonorOwnerOrAdmin(#donorId, authentication)")
    public DonorProfileResponse changeAvailability(Long donorId, DonorAvailabilityRequest request) {
        if (request == null || request.availabilityStatus() == null) {
            throw new InvalidOperationException("Availability status is required");
        }
        Donor donor = getDonor(donorId);
        donor.setAvailabilityStatus(request.availabilityStatus());
        return toProfileResponse(donorRepository.save(donor));
    }

    @Transactional(readOnly = true)
    @PreAuthorize("@authorizationService.isDonorOwnerOrAdmin(#donorId, authentication)")
    public DonorProfileResponse getProfile(Long donorId) {
        return toProfileResponse(getDonor(donorId));
    }

    @Transactional(readOnly = true)
    @PreAuthorize("isAuthenticated()")
    public Optional<DonorProfileResponse> getOwnProfile() {
        return donorRepository.findByUserId(currentUserService.requireCurrentUser().getId())
            .map(this::toProfileResponse);
    }

    private Donor getDonor(Long donorId) {
        if (donorId == null) {
            throw new InvalidOperationException("Donor id is required");
        }
        return donorRepository.findById(donorId)
            .orElseThrow(() -> new ResourceNotFoundException("Donor", donorId));
    }

    private void requireRequest(Object request) {
        if (request == null) {
            throw new InvalidOperationException("Request data is required");
        }
    }

    private DonorProfileResponse toProfileResponse(Donor donor) {
        User user = donor.getUser();
        return new DonorProfileResponse(
            donor.getId(), user.getId(), user.getFullName(), user.getEmail(), user.getPhone(),
            donor.getBloodGroup(), donor.getAvailabilityStatus(), donor.getCity(), donor.getLastDonationDate());
    }
}
