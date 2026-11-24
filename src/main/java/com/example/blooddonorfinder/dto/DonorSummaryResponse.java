package com.example.blooddonorfinder.dto;

import com.example.blooddonorfinder.entity.AvailabilityStatus;
import com.example.blooddonorfinder.entity.BloodGroup;

public record DonorSummaryResponse(
    Long donorId,
    String fullName,
    BloodGroup bloodGroup,
    AvailabilityStatus availabilityStatus,
    String city
) {
}
