package com.example.leave.dto;

import com.example.leave.model.FinalDecision;
import com.example.leave.model.LeaveRequestStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

public record LeaveRequestDetailDto(
        Long id,
        String requestRef,
        String requesterName,
        String requesterEmail,
        String leaveType,
        LocalDate requestedStartDate,
        LocalDate requestedEndDate,
        BigDecimal requestedDays,
        LeaveRequestStatus status,
        FinalDecision finalDecision,
        boolean requiresDocument,
        OffsetDateTime receivedAt,
        String reason,
        String rawBody,
        String decisionReason,
        BigDecimal currentBalanceDays,
        List<LeaveDocumentDto> documents,
        AgentRunDto latestAgentRun,
        List<AuditEventDto> auditTrail
) {
}

