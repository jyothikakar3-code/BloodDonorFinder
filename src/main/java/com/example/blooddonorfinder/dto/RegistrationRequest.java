package com.example.blooddonorfinder.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Credentials and contact details collected when a public user registers. */
public record RegistrationRequest(
    @NotBlank(message = "Full name is required") @Size(max = 120) String fullName,
    @NotBlank(message = "Email is required") @Email(message = "Enter a valid email address")
        @Size(max = 180) String email,
    @Size(max = 30) String phone,
    @NotBlank(message = "Password is required") @Size(min = 12, max = 72,
        message = "Password must contain 12 to 72 characters") String password,
    @NotBlank(message = "Please confirm your password") String passwordConfirmation
) {
}
