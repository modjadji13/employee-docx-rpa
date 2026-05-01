package com.example.leave.dto;

import java.math.BigDecimal;
import java.util.List;

public record AgentAnalysisRequest(
        String requestId,
        Requester requester,
        Message message,
        List<Attachment> attachments,
        PolicyContext policyContext
) {
    public record Requester(String employeeId, String fullName, String email) {
    }

    public record Message(String subject, String body) {
    }

    public record Attachment(String fileName, String mimeType, String base64) {
    }

    public record PolicyContext(List<LeaveBalanceItem> leaveBalances) {
    }

    public record LeaveBalanceItem(String leaveType, BigDecimal balanceDays) {
    }
}

