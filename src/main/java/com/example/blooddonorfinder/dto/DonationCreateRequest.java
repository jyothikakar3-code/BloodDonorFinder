package com.example.blooddonorfinder.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record DonationCreateRequest(
    @NotNull Long donorId,
    Long bloodRequestId,
    Long hospitalId,
    @NotNull @PastOrPresent LocalDate donationDate,
    @Positive int unitsDonated,
    @Size(max = 500) String notes
) {
}
