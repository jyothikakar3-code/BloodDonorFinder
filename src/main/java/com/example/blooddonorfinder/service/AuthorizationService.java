package com.example.blooddonorfinder.service;

import com.example.blooddonorfinder.entity.User;
import com.example.blooddonorfinder.entity.UserRole;
import com.example.blooddonorfinder.repository.BloodRequestRepository;
import com.example.blooddonorfinder.repository.DonorRepository;
import com.example.blooddonorfinder.repository.RequestResponseRepository;
import com.example.blooddonorfinder.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

/** Centralized ownership and role checks used by method-security expressions. */
@Service("authorizationService")
@Transactional(readOnly = true)
public class AuthorizationService {

    private final UserRepository userRepository;
    private final DonorRepository donorRepository;
    private final BloodRequestRepository bloodRequestRepository;
    private final RequestResponseRepository responseRepository;

    public AuthorizationService(UserRepository userRepository, DonorRepository donorRepository,
                                BloodRequestRepository bloodRequestRepository,
                                RequestResponseRepository responseRepository) {
        this.userRepository = userRepository;
        this.donorRepository = donorRepository;
        this.bloodRequestRepository = bloodRequestRepository;
        this.responseRepository = responseRepository;
    }

    public boolean isDonorOwnerOrAdmin(Long donorId, Authentication authentication) {
        return isAdmin(authentication) || currentUser(authentication)
            .map(user -> donorRepository.findById(donorId)
                .map(donor -> donor.getUser().getId().equals(user.getId())).orElse(false))
            .orElse(false);
    }

    public boolean isRequestOwnerAdminOrAssignedHospitalStaff(Long requestId, Authentication authentication) {
        return currentUser(authentication).map(user -> bloodRequestRepository.findById(requestId)
            .map(request -> user.getRole() == UserRole.ADMIN
                || request.getRequester().getId().equals(user.getId())
                || (user.getRole() == UserRole.HOSPITAL_STAFF && user.getHospital() != null
                    && request.getHospital() != null
                    && user.getHospital().getId().equals(request.getHospital().getId())))
            .orElse(false)).orElse(false);
    }

    public boolean isResponseOwnerOrAdmin(Long responseId, Authentication authentication) {
        return isAdmin(authentication) || currentUser(authentication)
            .map(user -> responseRepository.findById(responseId)
                .map(response -> response.getDonor().getUser().getId().equals(user.getId())).orElse(false))
            .orElse(false);
    }

    public boolean isSelfOrAdmin(Long userId, Authentication authentication) {
        return isAdmin(authentication) || currentUser(authentication)
            .map(user -> user.getId().equals(userId)).orElse(false);
    }

    public boolean isAdminOrAssignedHospitalStaff(Long hospitalId, Authentication authentication) {
        return currentUser(authentication).map(user -> user.getRole() == UserRole.ADMIN
            || (user.getRole() == UserRole.HOSPITAL_STAFF && user.getHospital() != null
                && hospitalId != null && user.getHospital().getId().equals(hospitalId))).orElse(false);
    }

    public boolean mayCreateRequestForHospital(Long hospitalId, Authentication authentication) {
        return currentUser(authentication).map(user -> user.getRole() != UserRole.HOSPITAL_STAFF
            || (user.getHospital() != null && hospitalId != null
                && user.getHospital().getId().equals(hospitalId))).orElse(false);
    }

    private boolean isAdmin(Authentication authentication) {
        return currentUser(authentication).map(user -> user.getRole() == UserRole.ADMIN).orElse(false);
    }

    private java.util.Optional<User> currentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
            || "anonymousUser".equals(authentication.getName())) {
            return java.util.Optional.empty();
        }
        return userRepository.findByEmailIgnoreCase(authentication.getName().toLowerCase(Locale.ROOT));
    }
}
