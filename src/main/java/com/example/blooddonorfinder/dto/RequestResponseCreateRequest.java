package com.example.blooddonorfinder.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RequestResponseCreateRequest(
    @NotNull Long bloodRequestId,
    @Size(max = 500) String message
) {
}
