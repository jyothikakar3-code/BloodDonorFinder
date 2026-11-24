package com.example.blooddonorfinder.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record HospitalCreateRequest(
    @NotBlank @Size(max = 160) String name,
    @NotBlank @Size(max = 255) String address,
    @Size(max = 100) String city,
    @Size(max = 30) String phone,
    @Email @Size(max = 180) String email
) { }
