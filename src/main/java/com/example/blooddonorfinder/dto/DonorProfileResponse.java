package com.example.blooddonorfinder.dto;

import com.example.blooddonorfinder.entity.AvailabilityStatus;
import com.example.blooddonorfinder.entity.BloodGroup;

import java.time.LocalDate;

public record DonorProfileResponse(
    Long donorId,
    Long userId,
    String fullName,
    String email,
    String phone,
    BloodGroup bloodGroup,
    AvailabilityStatus availabilityStatus,
    String city,
    LocalDate lastDonationDate
) {
}
