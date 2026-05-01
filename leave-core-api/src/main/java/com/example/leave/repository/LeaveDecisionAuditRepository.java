package com.example.leave.repository;

import com.example.leave.model.LeaveDecisionAudit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LeaveDecisionAuditRepository extends JpaRepository<LeaveDecisionAudit, Long> {
    List<LeaveDecisionAudit> findByLeaveRequestIdOrderByCreatedAtAsc(Long leaveRequestId);
}

