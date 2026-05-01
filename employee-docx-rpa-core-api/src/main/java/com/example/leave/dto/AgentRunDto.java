package com.example.leave.dto;

import java.math.BigDecimal;

public record AgentRunDto(
        Long id,
        String agentName,
        String modelName,
        String status,
        String recommendationStatus,
        BigDecimal confidenceScore,
        String responsePayload
) {
}

