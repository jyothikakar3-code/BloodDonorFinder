package com.example.blooddonorfinder.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReportCreateRequest(
    Long reportedUserId,
    Long bloodRequestId,
    @NotBlank @Size(max = 1000) String reason
) {
}
