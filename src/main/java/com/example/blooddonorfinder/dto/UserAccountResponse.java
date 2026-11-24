package com.example.blooddonorfinder.dto;

import com.example.blooddonorfinder.entity.UserRole;

import java.time.Instant;

/** Safe account summary; deliberately excludes password data. */
public record UserAccountResponse(Long id, String fullName, String email, String phone, UserRole role,
                                  Long hospitalId, boolean active, Instant createdAt) { }
