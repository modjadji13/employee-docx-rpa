package com.example.leave.repository;

import com.example.leave.model.AgentRun;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AgentRunRepository extends JpaRepository<AgentRun, Long> {
    Optional<AgentRun> findTopByLeaveRequestIdOrderByCreatedAtDesc(Long leaveRequestId);
}

