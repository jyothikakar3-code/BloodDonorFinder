package com.example.blooddonorfinder.dto;

import com.example.blooddonorfinder.entity.RequestStatus;
import jakarta.validation.constraints.NotNull;

public record RequestStatusChangeRequest(@NotNull RequestStatus status) { }
