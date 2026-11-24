package com.example.blooddonorfinder.exception;

import java.time.Instant;

/**
 * Stable error payload for the future REST controller layer.
 */
public record ApiError(Instant timestamp, int status, String error, String message) {
}
