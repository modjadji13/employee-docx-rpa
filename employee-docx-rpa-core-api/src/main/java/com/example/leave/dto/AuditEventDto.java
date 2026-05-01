package com.example.leave.dto;

import java.time.OffsetDateTime;

public record AuditEventDto(
        String actorType,
        String actorId,
        String action,
        String previousStatus,
        String newStatus,
        String notes,
        OffsetDateTime createdAt
) {
}

