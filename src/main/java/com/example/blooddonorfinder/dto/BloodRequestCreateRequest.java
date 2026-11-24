package com.example.blooddonorfinder.dto;

import com.example.blooddonorfinder.entity.BloodGroup;
import com.example.blooddonorfinder.entity.UrgencyLevel;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record BloodRequestCreateRequest(
    Long hospitalId,
    @NotNull BloodGroup bloodGroup,
    @Positive int unitsRequired,
    @NotNull UrgencyLevel urgency,
    @Size(max = 1000) String description,
    @FutureOrPresent LocalDate neededBy
) {
}
