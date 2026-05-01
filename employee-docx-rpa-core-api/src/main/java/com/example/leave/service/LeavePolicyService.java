package com.example.leave.service;

import com.example.leave.config.LeavePolicyProperties;
import com.example.leave.dto.AgentAnalysisResponse;
import com.example.leave.model.FinalDecision;
import com.example.leave.model.LeaveDocument;
import com.example.leave.model.LeaveRequest;
import com.example.leave.model.LeaveRequestStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class LeavePolicyService {

    private final LeavePolicyProperties properties;

    public PolicyOutcome evaluate(LeaveRequest request, AgentAnalysisResponse analysis, BigDecimal currentBalance) {
        String leaveType = safeLower(analysis.leaveType());
        BigDecimal requestedDays = analysis.requestedDays() == null ? BigDecimal.ZERO : analysis.requestedDays();
        boolean requiresDocument = requiresDocument(leaveType, requestedDays);
        AgentAnalysisResponse.DocumentCheck documentCheck = analysis.documentCheck();
        List<LeaveDocument> documents = request.getDocuments();

        if (analysis.requestedStartDate() != null && analysis.requestedEndDate() != null
                && analysis.requestedStartDate().isAfter(analysis.requestedEndDate())) {
            return new PolicyOutcome(LeaveRequestStatus.FLAGGED_FOR_REVIEW, FinalDecision.FLAGGED_FOR_REVIEW,
                    "The requested start date is after the end date.", currentBalance, requiresDocument);
        }

        if (requiresDocument && documents.isEmpty()) {
            return new PolicyOutcome(LeaveRequestStatus.AWAITING_DOCUMENT, FinalDecision.AWAITING_DOCUMENT,
                    "Supporting document is required before approval.", currentBalance, true);
        }

        if (requiresDocument && documentCheck != null && !documentCheck.valid()) {
            return new PolicyOutcome(LeaveRequestStatus.FLAGGED_FOR_REVIEW, FinalDecision.FLAGGED_FOR_REVIEW,
                    emptyFallback(documentCheck.notes(), "Attached document could not be validated."), currentBalance, true);
        }

        if ("annual".equals(leaveType) && currentBalance != null && requestedDays.compareTo(currentBalance) > 0) {
            return new PolicyOutcome(LeaveRequestStatus.REJECTED, FinalDecision.REJECTED,
                    "Requested days exceed the current annual leave balance.", currentBalance, requiresDocument);
        }

        if (documentCheck != null && documentCheck.extractedDocumentDate() != null && analysis.requestedStartDate() != null) {
            LocalDate documentDate = documentCheck.extractedDocumentDate();
            if (documentDate.isAfter(analysis.requestedEndDate() == null ? analysis.requestedStartDate() : analysis.requestedEndDate().plusDays(3))) {
                return new PolicyOutcome(LeaveRequestStatus.FLAGGED_FOR_REVIEW, FinalDecision.FLAGGED_FOR_REVIEW,
                        "Document date does not reasonably support the requested leave period.", currentBalance, requiresDocument);
            }
        }

        return new PolicyOutcome(LeaveRequestStatus.APPROVED, FinalDecision.APPROVED,
                emptyFallback(analysis.recommendation() == null ? null : analysis.recommendation().rationale(),
                        "Request passed automated policy checks."),
                currentBalance, requiresDocument);
    }

    private boolean requiresDocument(String leaveType, BigDecimal days) {
        if ("sick".equals(leaveType) && days.compareTo(BigDecimal.valueOf(properties.sickNoteThresholdDays())) > 0) {
            return true;
        }
        return "family".equals(leaveType) && properties.familyDocumentRequired();
    }

    private String safeLower(String value) {
        return value == null ? "" : value.trim().toLowerCase();
    }

    private String emptyFallback(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    public record PolicyOutcome(
            LeaveRequestStatus status,
            FinalDecision finalDecision,
            String reason,
            BigDecimal currentBalance,
            boolean requiresDocument
    ) {
    }
}

