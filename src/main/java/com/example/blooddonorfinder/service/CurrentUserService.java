package com.example.blooddonorfinder.service;

import com.example.blooddonorfinder.entity.User;
import com.example.blooddonorfinder.exception.ResourceNotFoundException;
import com.example.blooddonorfinder.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.Locale;

/** Resolves the application user from the server-managed authenticated session. */
@Service
public class CurrentUserService {

    private final UserRepository userRepository;

    public CurrentUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User requireCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
            || "anonymousUser".equals(authentication.getName())) {
            throw new ResourceNotFoundException("Authenticated user", null);
        }
        return userRepository.findByEmailIgnoreCase(authentication.getName().toLowerCase(Locale.ROOT))
            .orElseThrow(() -> new ResourceNotFoundException("Authenticated user", null));
    }
}
