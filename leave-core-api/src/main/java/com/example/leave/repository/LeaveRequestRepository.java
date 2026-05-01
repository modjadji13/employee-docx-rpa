package com.example.leave.repository;

import com.example.leave.model.LeaveRequest;
import com.example.leave.model.LeaveRequestStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {

    Page<LeaveRequest> findByStatus(LeaveRequestStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"documents", "employee"})
    Optional<LeaveRequest> findWithDocumentsById(Long id);
}

