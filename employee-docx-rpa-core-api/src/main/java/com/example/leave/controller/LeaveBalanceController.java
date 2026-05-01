package com.example.leave.controller;

import com.example.leave.dto.LeaveBalanceView;
import com.example.leave.service.LeaveRequestService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/leave-balances")
@RequiredArgsConstructor
public class LeaveBalanceController {

    private final LeaveRequestService leaveRequestService;

    @GetMapping("/{employeeId}")
    public LeaveBalanceView getBalances(@PathVariable Long employeeId) {
        return leaveRequestService.getBalances(employeeId);
    }
}

