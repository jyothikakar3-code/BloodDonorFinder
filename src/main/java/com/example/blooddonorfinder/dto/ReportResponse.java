package com.example.blooddonorfinder.dto;

import java.time.Instant;

public record ReportResponse(
    Long id,
    Long reporterId,
    Long reportedUserId,
    Long bloodRequestId,
    String reason,
    boolean resolved,
    Instant createdAt
) {
}
