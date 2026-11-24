package com.example.blooddonorfinder.dto;

import com.example.blooddonorfinder.entity.ReportModerationActionType;
import java.time.Instant;

public record ReportModerationActionResponse(Long id, Long reviewerId, ReportModerationActionType action, String reason, Instant createdAt) { }
