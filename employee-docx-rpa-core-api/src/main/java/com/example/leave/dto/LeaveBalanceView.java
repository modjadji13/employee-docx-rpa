package com.example.leave.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record LeaveBalanceView(Long employeeId, List<BalanceItem> balances) {
    public record BalanceItem(String leaveType, BigDecimal balanceDays, LocalDate asOfDate) {
    }
}

