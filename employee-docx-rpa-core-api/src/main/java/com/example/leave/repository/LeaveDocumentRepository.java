package com.example.leave.repository;

import com.example.leave.model.LeaveDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LeaveDocumentRepository extends JpaRepository<LeaveDocument, Long> {
    List<LeaveDocument> findByLeaveRequestId(Long leaveRequestId);
}

