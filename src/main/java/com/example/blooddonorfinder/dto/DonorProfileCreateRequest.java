package com.example.blooddonorfinder.dto;

import com.example.blooddonorfinder.entity.BloodGroup;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Donor-only profile data; identity is always obtained from the authenticated session. */
public record DonorProfileCreateRequest(
    @NotNull BloodGroup bloodGroup,
    @NotBlank @Size(max = 100) String city
) {
}
