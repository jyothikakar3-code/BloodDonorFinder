package com.example.blooddonorfinder.dto;

import com.example.blooddonorfinder.entity.AvailabilityStatus;
import com.example.blooddonorfinder.entity.BloodGroup;
import jakarta.validation.constraints.Size;

public record DonorSearchRequest(
    BloodGroup bloodGroup,
    AvailabilityStatus availabilityStatus,
    @Size(max = 100) String city
) {
}
