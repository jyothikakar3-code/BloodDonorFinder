package com.example.blooddonorfinder.dto;

import com.example.blooddonorfinder.entity.UserRole;

/** Safe account result that intentionally excludes credentials and password hashes. */
public record RegisteredUserResponse(Long id, String fullName, String email, UserRole role) {
}
