package com.example.blooddonorfinder.service;

import com.example.blooddonorfinder.dto.AdminBootstrapRequest;
import com.example.blooddonorfinder.dto.UserAccountResponse;
import com.example.blooddonorfinder.entity.AdminBootstrapState;
import com.example.blooddonorfinder.entity.User;
import com.example.blooddonorfinder.entity.UserRole;
import com.example.blooddonorfinder.exception.DuplicateResourceException;
import com.example.blooddonorfinder.exception.InvalidOperationException;
import com.example.blooddonorfinder.repository.AdminBootstrapStateRepository;
import com.example.blooddonorfinder.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;

/** Provisioning gate for exactly one initial administrator. */
@Service
public class AdminBootstrapService {
    private final AdminBootstrapStateRepository stateRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String bootstrapToken;

    public AdminBootstrapService(AdminBootstrapStateRepository stateRepository, UserRepository userRepository,
                                 PasswordEncoder passwordEncoder,
                                 @Value("${app.admin-bootstrap-token:}") String bootstrapToken) {
        this.stateRepository = stateRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.bootstrapToken = bootstrapToken;
    }

    @Transactional
    public UserAccountResponse bootstrap(AdminBootstrapRequest request) {
        if (request == null || !request.password().equals(request.passwordConfirmation())) {
            throw new InvalidOperationException("Password confirmation does not match");
        }
        if (bootstrapToken.isBlank() || !safeEquals(bootstrapToken, request.bootstrapToken())) {
            throw new InvalidOperationException("Administrator bootstrap is not available");
        }
        AdminBootstrapState state = stateRepository.findSingletonForUpdate()
            .orElseThrow(() -> new InvalidOperationException("Administrator bootstrap state is unavailable"));
        if (state.isBootstrapCompleted() || userRepository.existsByRole(UserRole.ADMIN)) {
            throw new InvalidOperationException("Administrator bootstrap has already been completed");
        }
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("An account with this email address already exists");
        }
        User administrator = userRepository.save(new User(request.fullName().trim(), email, normalize(request.phone()),
            passwordEncoder.encode(request.password()), UserRole.ADMIN));
        state.complete(administrator);
        stateRepository.save(state);
        return toResponse(administrator);
    }

    private boolean safeEquals(String expected, String supplied) {
        if (supplied == null) return false;
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] expectedDigest = digest.digest(expected.getBytes(StandardCharsets.UTF_8));
            byte[] suppliedDigest = digest.digest(supplied.getBytes(StandardCharsets.UTF_8));
            return MessageDigest.isEqual(expectedDigest, suppliedDigest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }
    private String normalize(String value) { return value == null || value.isBlank() ? null : value.trim(); }
    private UserAccountResponse toResponse(User user) {
        return new UserAccountResponse(user.getId(), user.getFullName(), user.getEmail(), user.getPhone(), user.getRole(),
            user.getHospital() == null ? null : user.getHospital().getId(), user.isActive(), user.getCreatedAt());
    }
}
