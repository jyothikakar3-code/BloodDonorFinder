package com.example.blooddonorfinder.service;

import com.example.blooddonorfinder.dto.AccountStatusUpdateRequest;
import com.example.blooddonorfinder.dto.StaffProvisionRequest;
import com.example.blooddonorfinder.dto.UserAccountResponse;
import com.example.blooddonorfinder.entity.Hospital;
import com.example.blooddonorfinder.entity.User;
import com.example.blooddonorfinder.entity.UserRole;
import com.example.blooddonorfinder.exception.DuplicateResourceException;
import com.example.blooddonorfinder.exception.InvalidOperationException;
import com.example.blooddonorfinder.exception.ResourceNotFoundException;
import com.example.blooddonorfinder.repository.HospitalRepository;
import com.example.blooddonorfinder.repository.UserRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class UserAdministrationService {
    private final UserRepository users;
    private final HospitalRepository hospitals;
    private final PasswordEncoder encoder;
    private final CurrentUserService currentUser;
    public UserAdministrationService(UserRepository users, HospitalRepository hospitals, PasswordEncoder encoder,
                                     CurrentUserService currentUser) {
        this.users = users; this.hospitals = hospitals; this.encoder = encoder; this.currentUser = currentUser;
    }
    @Transactional(readOnly = true) @PreAuthorize("hasRole('ADMIN')")
    public List<UserAccountResponse> list() { return users.findAllByOrderByCreatedAtDesc().stream().map(this::toResponse).toList(); }
    @Transactional @PreAuthorize("hasRole('ADMIN')")
    public UserAccountResponse provisionStaff(StaffProvisionRequest request) {
        if (request == null || !request.password().equals(request.passwordConfirmation())) throw new InvalidOperationException("Password confirmation does not match");
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmailIgnoreCase(email)) throw new DuplicateResourceException("An account with this email address already exists");
        Hospital hospital = hospitals.findById(request.hospitalId()).orElseThrow(() -> new ResourceNotFoundException("Hospital", request.hospitalId()));
        if (!hospital.isActive()) throw new InvalidOperationException("Hospital must be active before assigning staff");
        User user = new User(request.fullName().trim(), email, normalize(request.phone()), encoder.encode(request.password()), UserRole.HOSPITAL_STAFF);
        user.setHospital(hospital);
        return toResponse(users.save(user));
    }
    @Transactional @PreAuthorize("hasRole('ADMIN')")
    public UserAccountResponse changeAccountStatus(Long userId, AccountStatusUpdateRequest request) {
        if (request == null) throw new InvalidOperationException("Account status is required");
        User target = users.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User", userId));
        User administrator = currentUser.requireCurrentUser();
        if (target.getId().equals(administrator.getId()) && !request.active()) throw new InvalidOperationException("Administrators cannot suspend their own account");
        target.changeActiveState(request.active(), administrator, request.reason().trim());
        return toResponse(users.save(target));
    }
    private String normalize(String value) { return value == null || value.isBlank() ? null : value.trim(); }
    private UserAccountResponse toResponse(User user) { return new UserAccountResponse(user.getId(), user.getFullName(), user.getEmail(), user.getPhone(), user.getRole(), user.getHospital() == null ? null : user.getHospital().getId(), user.isActive(), user.getCreatedAt()); }
}
