package com.example.leave.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record AgentAnalysisResponse(
        String leaveType,
        String reason,
        LocalDate requestedStartDate,
        LocalDate requestedEndDate,
        BigDecimal requestedDays,
        String requesterName,
        DocumentCheck documentCheck,
        Recommendation recommendation
) {
    public record DocumentCheck(
            boolean required,
            boolean present,
            String documentType,
            boolean valid,
            String notes,
            String extractedSubjectName,
            LocalDate extractedDocumentDate
    ) {
    }

    public record Recommendation(
            String status,
            BigDecimal confidence,
            boolean needsHumanReview,
            String rationale
    ) {
    }
}

