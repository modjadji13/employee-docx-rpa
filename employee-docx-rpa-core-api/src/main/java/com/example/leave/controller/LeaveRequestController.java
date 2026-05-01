package com.example.leave.controller;

import com.example.leave.dto.LeaveRequestDetailDto;
import com.example.leave.dto.LeaveRequestSummaryDto;
import com.example.leave.dto.ManualDecisionRequest;
import com.example.leave.dto.RequestDocumentCommand;
import com.example.leave.service.LeaveRequestService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/leave-requests")
@RequiredArgsConstructor
public class LeaveRequestController {

    private final LeaveRequestService leaveRequestService;

    @GetMapping
    public Page<LeaveRequestSummaryDto> list(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return leaveRequestService.listRequests(status, page, size);
    }

    @GetMapping("/{id}")
    public LeaveRequestDetailDto detail(@PathVariable Long id) {
        return leaveRequestService.getRequestDetail(id);
    }

    @PostMapping("/{id}/decision")
    public LeaveRequestDetailDto manualDecision(@PathVariable Long id, @Valid @RequestBody ManualDecisionRequest request) {
        return leaveRequestService.applyManualDecision(id, request);
    }

    @PostMapping("/{id}/request-document")
    public void requestDocument(@PathVariable Long id, @Valid @RequestBody RequestDocumentCommand command) {
        leaveRequestService.requestDocument(id, command);
    }
}

