package com.example.blooddonorfinder.dto;

import com.example.blooddonorfinder.entity.AvailabilityStatus;
import jakarta.validation.constraints.NotNull;

public record DonorAvailabilityRequest(@NotNull AvailabilityStatus availabilityStatus) {
}
