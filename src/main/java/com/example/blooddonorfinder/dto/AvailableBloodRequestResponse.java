package com.example.blooddonorfinder.dto;

import com.example.blooddonorfinder.entity.BloodGroup;
import com.example.blooddonorfinder.entity.RequestStatus;
import com.example.blooddonorfinder.entity.UrgencyLevel;

import java.time.Instant;
import java.time.LocalDate;

/** Donor-facing request summary; requester identity is intentionally excluded. */
public record AvailableBloodRequestResponse(
    Long id,
    BloodGroup bloodGroup,
    int unitsRequired,
    UrgencyLevel urgency,
    RequestStatus status,
    String description,
    LocalDate neededBy,
    Instant createdAt
) {
}
