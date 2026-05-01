package com.example.leave.controller;

import com.example.leave.dto.InboundEmailRequest;
import com.example.leave.dto.LeaveRequestDetailDto;
import com.example.leave.service.LeaveRequestService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/intake")
@RequiredArgsConstructor
public class LeaveIntakeController {

    private final LeaveRequestService leaveRequestService;

    @PostMapping("/email")
    @ResponseStatus(HttpStatus.CREATED)
    public LeaveRequestDetailDto ingestEmail(@Valid @RequestBody InboundEmailRequest request) {
        return leaveRequestService.ingestEmail(request);
    }
}

