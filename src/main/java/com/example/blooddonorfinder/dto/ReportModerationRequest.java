package com.example.blooddonorfinder.dto;

import com.example.blooddonorfinder.entity.ReportModerationStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReportModerationRequest(
    @NotNull ReportModerationStatus status,
    @NotBlank @Size(max = 1000) String reason,
    boolean suspendReportedUser
) { }
