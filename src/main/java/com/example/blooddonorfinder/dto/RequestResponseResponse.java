package com.example.blooddonorfinder.dto;

import com.example.blooddonorfinder.entity.ResponseStatus;

import java.time.Instant;

public record RequestResponseResponse(
    Long id,
    Long bloodRequestId,
    Long donorId,
    ResponseStatus status,
    String message,
    Instant respondedAt
) {
}
