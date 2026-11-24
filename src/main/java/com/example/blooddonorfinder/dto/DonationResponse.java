package com.example.blooddonorfinder.dto;

import java.time.LocalDate;

public record DonationResponse(
    Long id,
    Long donorId,
    Long bloodRequestId,
    Long hospitalId,
    LocalDate donationDate,
    int unitsDonated,
    String notes
) {
}
