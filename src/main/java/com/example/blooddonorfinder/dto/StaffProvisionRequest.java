package com.example.blooddonorfinder.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record StaffProvisionRequest(
    @NotBlank @Size(max = 120) String fullName,
    @NotBlank @Email @Size(max = 180) String email,
    @Size(max = 30) String phone,
    @NotBlank @Size(min = 12, max = 72) String password,
    @NotBlank String passwordConfirmation,
    @NotNull Long hospitalId
) { }
