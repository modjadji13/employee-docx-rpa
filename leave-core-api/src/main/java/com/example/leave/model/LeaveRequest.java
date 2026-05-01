package com.example.leave.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "leave_requests")
@Getter
@Setter
@NoArgsConstructor
public class LeaveRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "request_ref", nullable = false, unique = true)
    private String requestRef;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id")
    private Employee employee;

    @Column(name = "requester_name")
    private String requesterName;

    @Column(name = "requester_email", nullable = false)
    private String requesterEmail;

    @Enumerated(EnumType.STRING)
    @Column(name = "source_channel", nullable = false)
    private SourceChannel sourceChannel;

    @Column(name = "source_message_id")
    private String sourceMessageId;

    @Column(name = "email_subject")
    private String emailSubject;

    @Column(name = "raw_body", nullable = false, columnDefinition = "TEXT")
    private String rawBody;

    @Column(name = "leave_type")
    private String leaveType;

    @Column(columnDefinition = "TEXT")
    private String reason;

    @Column(name = "requested_start_date")
    private LocalDate requestedStartDate;

    @Column(name = "requested_end_date")
    private LocalDate requestedEndDate;

    @Column(name = "requested_days")
    private BigDecimal requestedDays;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private LeaveRequestStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "final_decision")
    private FinalDecision finalDecision;

    @Column(name = "decision_reason", columnDefinition = "TEXT")
    private String decisionReason;

    @Column(name = "requires_document", nullable = false)
    private boolean requiresDocument;

    @Column(name = "current_balance_days")
    private BigDecimal currentBalanceDays;

    @Column(name = "received_at", nullable = false)
    private OffsetDateTime receivedAt;

    @Column(name = "analyzed_at")
    private OffsetDateTime analyzedAt;

    @Column(name = "decided_at")
    private OffsetDateTime decidedAt;

    @Column(name = "replied_at")
    private OffsetDateTime repliedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @OneToMany(mappedBy = "leaveRequest", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<LeaveDocument> documents = new ArrayList<>();

    @PrePersist
    void onCreate() {
        OffsetDateTime now = OffsetDateTime.now();
        createdAt = now;
        updatedAt = now;
        if (receivedAt == null) {
            receivedAt = now;
        }
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = OffsetDateTime.now();
    }
}

