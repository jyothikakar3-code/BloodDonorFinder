package com.example.blooddonorfinder.service;

import com.example.blooddonorfinder.entity.User;
import com.example.blooddonorfinder.repository.UserRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Optional;

/** Loads only credential and authority data required by Spring Security. */
@Service
public class DatabaseUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public DatabaseUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        Optional<User> user = userRepository.findByEmailIgnoreCase(email.trim().toLowerCase(Locale.ROOT));
        User account = user.filter(value -> value.getPasswordHash() != null && !value.getPasswordHash().isBlank())
            .orElseThrow(() -> new UsernameNotFoundException("Invalid email or password"));
        return org.springframework.security.core.userdetails.User.withUsername(account.getEmail())
            .password(account.getPasswordHash())
            .authorities(new SimpleGrantedAuthority("ROLE_" + account.getRole().name()))
            .disabled(!account.isActive())
            .build();
    }
}
