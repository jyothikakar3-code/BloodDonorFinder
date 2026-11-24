package com.example.blooddonorfinder.service;

import com.example.blooddonorfinder.dto.RegisteredUserResponse;
import com.example.blooddonorfinder.dto.RegistrationRequest;
import com.example.blooddonorfinder.entity.User;
import com.example.blooddonorfinder.entity.UserRole;
import com.example.blooddonorfinder.exception.DuplicateResourceException;
import com.example.blooddonorfinder.exception.InvalidOperationException;
import com.example.blooddonorfinder.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class RegistrationService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public RegistrationService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public RegisteredUserResponse register(RegistrationRequest request) {
        if (request == null) {
            throw new InvalidOperationException("Registration details are required");
        }
        if (!request.password().equals(request.passwordConfirmation())) {
            throw new InvalidOperationException("Password confirmation does not match");
        }
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("An account with this email address already exists");
        }

        User user = new User(request.fullName().trim(), email, normalizePhone(request.phone()),
            passwordEncoder.encode(request.password()), UserRole.USER);
        User saved = userRepository.save(user);
        return new RegisteredUserResponse(saved.getId(), saved.getFullName(), saved.getEmail(), saved.getRole());
    }

    private String normalizePhone(String phone) {
        return phone == null || phone.isBlank() ? null : phone.trim();
    }
}
