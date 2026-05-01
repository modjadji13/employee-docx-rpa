package com.example.leave;

import com.example.leave.config.LeavePolicyProperties;
import com.example.leave.dto.AgentAnalysisResponse;
import com.example.leave.model.LeaveRequest;
import com.example.leave.model.LeaveRequestStatus;
import com.example.leave.service.LeavePolicyService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LeavePolicyServiceTest {

    @Test
    void flagsWhenSickLeaveNeedsMissingDocument() {
        LeavePolicyService service = new LeavePolicyService(new LeavePolicyProperties(2, true));
        LeaveRequest request = new LeaveRequest();

        AgentAnalysisResponse response = new AgentAnalysisResponse(
                "sick",
                "flu",
                LocalDate.parse("2026-05-04"),
                LocalDate.parse("2026-05-06"),
                BigDecimal.valueOf(3),
                "Jane Smith",
                new AgentAnalysisResponse.DocumentCheck(true, false, null, false, "No document supplied.", null, null),
                new AgentAnalysisResponse.Recommendation("REQUEST_DOCUMENT", BigDecimal.valueOf(0.7), true, "Need a sick note.")
        );

        LeavePolicyService.PolicyOutcome outcome = service.evaluate(request, response, BigDecimal.TEN);
        assertEquals(LeaveRequestStatus.AWAITING_DOCUMENT, outcome.status());
    }
}
