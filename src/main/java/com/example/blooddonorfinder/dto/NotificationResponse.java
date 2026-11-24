package com.example.blooddonorfinder.dto;

import java.time.Instant;

public record NotificationResponse(
    Long id,
    Long recipientId,
    String title,
    String message,
    boolean read,
    Instant createdAt
) {
}
