package com.example.blooddonorfinder.dto;

import com.example.blooddonorfinder.entity.BloodGroup;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record DonorProfileUpdateRequest(
    @NotBlank @Size(max = 120) String fullName,
    @NotBlank @Email @Size(max = 180) String email,
    @Size(max = 30) String phone,
    @NotNull BloodGroup bloodGroup,
    @NotBlank @Size(max = 100) String city
) {
}
