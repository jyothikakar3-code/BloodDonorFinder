package com.example.blooddonorfinder.dto;

import com.example.blooddonorfinder.entity.ResponseStatus;
import jakarta.validation.constraints.NotNull;

public record RequestResponseUpdateRequest(@NotNull ResponseStatus status) {
}
