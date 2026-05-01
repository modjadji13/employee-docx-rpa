package com.example.leave.repository;

import com.example.leave.model.LeaveBalance;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface LeaveBalanceRepository extends JpaRepository<LeaveBalance, Long> {
    Optional<LeaveBalance> findTopByEmployeeIdAndLeaveTypeOrderByAsOfDateDesc(Long employeeId, String leaveType);
}

