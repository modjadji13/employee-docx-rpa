package com.example.leave.service;

import com.example.leave.dto.*;
import com.example.leave.model.*;
import com.example.leave.repository.*;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LeaveRequestService {

    private final LeaveRequestRepository leaveRequestRepository;
    private final LeaveDocumentRepository leaveDocumentRepository;
    private final LeaveDecisionAuditRepository auditRepository;
    private final AgentRunRepository agentRunRepository;
    private final EmployeeRepository employeeRepository;
    private final LeaveBalanceRepository leaveBalanceRepository;
    private final StorageService storageService;
    private final AgentClientService agentClientService;
    private final LeavePolicyService leavePolicyService;
    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    @Transactional
    public LeaveRequestDetailDto ingestEmail(InboundEmailRequest input) {
        LeaveRequest request = new LeaveRequest();
        request.setRequestRef("LR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        request.setRequesterEmail(input.senderEmail());
        request.setRequesterName(input.senderName());
        request.setSourceChannel(SourceChannel.EMAIL);
        request.setSourceMessageId(input.sourceMessageId());
        request.setEmailSubject(input.subject());
        request.setRawBody(input.body());
        request.setStatus(LeaveRequestStatus.RECEIVED);
        request.setEmployee(resolveEmployee(input.senderEmail(), input.senderName()).orElse(null));
        request = leaveRequestRepository.save(request);

        recordAudit(request, "system", "ingest-email", null, request.getStatus().name(), "Inbound leave email stored.");

        List<InboundAttachmentDto> attachments = input.attachments() == null ? List.of() : input.attachments();
        for (InboundAttachmentDto attachment : attachments) {
            StorageService.StoredFile storedFile = storageService.saveAttachment(request.getRequestRef(), attachment);
            LeaveDocument document = new LeaveDocument();
            document.setLeaveRequest(request);
            document.setFileName(attachment.fileName());
            document.setMimeType(attachment.mimeType());
            document.setStorageKey(storedFile.storageKey());
            document.setFileSizeBytes(storedFile.size());
            document.setSha256Hash(storedFile.sha256Hash());
            leaveDocumentRepository.save(document);
            request.getDocuments().add(document);
        }

        analyzeRequest(request.getId());
        return getRequestDetail(request.getId());
    }

    @Transactional
    public LeaveRequestDetailDto analyzeRequest(Long requestId) {
        LeaveRequest request = leaveRequestRepository.findWithDocumentsById(requestId)
                .orElseThrow(() -> new EntityNotFoundException("Leave request not found"));

        LeaveRequestStatus previousStatus = request.getStatus();
        request.setStatus(LeaveRequestStatus.ANALYZING);
        request.setAnalyzedAt(OffsetDateTime.now());
        leaveRequestRepository.save(request);
        recordAudit(request, "system", "start-analysis", previousStatus.name(), request.getStatus().name(), "Request sent to agent.");

        AgentAnalysisRequest payload = buildAgentRequest(request);
        AgentRun run = new AgentRun();
        run.setLeaveRequest(request);
        run.setAgentName("leave-intake-agent");
        run.setModelName("heuristic");
        run.setStatus("STARTED");
        run.setRequestPayload(toJson(payload));
        agentRunRepository.save(run);

        AgentAnalysisResponse response = agentClientService.analyze(payload);
        run.setStatus("COMPLETED");
        run.setRecommendationStatus(response.recommendation() == null ? null : response.recommendation().status());
        run.setConfidenceScore(response.recommendation() == null ? null : response.recommendation().confidence());
        run.setResponsePayload(toJson(response));
        run.setCompletedAt(OffsetDateTime.now());
        agentRunRepository.save(run);

        applyAnalysis(request, response);
        return mapDetail(request);
    }

    @Transactional(readOnly = true)
    public Page<LeaveRequestSummaryDto> listRequests(String status, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<LeaveRequest> result = status == null || status.isBlank()
                ? leaveRequestRepository.findAll(pageable)
                : leaveRequestRepository.findByStatus(LeaveRequestStatus.valueOf(status.toUpperCase()), pageable);
        return result.map(this::mapSummary);
    }

    @Transactional(readOnly = true)
    public LeaveRequestDetailDto getRequestDetail(Long id) {
        LeaveRequest request = leaveRequestRepository.findWithDocumentsById(id)
                .orElseThrow(() -> new EntityNotFoundException("Leave request not found"));
        return mapDetail(request);
    }

    @Transactional
    public LeaveRequestDetailDto applyManualDecision(Long id, ManualDecisionRequest input) {
        LeaveRequest request = leaveRequestRepository.findWithDocumentsById(id)
                .orElseThrow(() -> new EntityNotFoundException("Leave request not found"));

        LeaveRequestStatus previousStatus = request.getStatus();
        LeaveRequestStatus newStatus = switch (input.decision()) {
            case APPROVED -> LeaveRequestStatus.APPROVED;
            case REJECTED -> LeaveRequestStatus.REJECTED;
            case FLAGGED_FOR_REVIEW -> LeaveRequestStatus.FLAGGED_FOR_REVIEW;
            case AWAITING_DOCUMENT -> LeaveRequestStatus.AWAITING_DOCUMENT;
        };
        request.setFinalDecision(input.decision());
        request.setStatus(newStatus);
        request.setDecisionReason(input.notes());
        request.setDecidedAt(OffsetDateTime.now());
        leaveRequestRepository.save(request);
        recordAudit(request, "hr", "manual-decision", previousStatus.name(), newStatus.name(), input.notes());
        notificationService.sendDecisionEmail(request, buildDecisionMessage(request));
        return mapDetail(request);
    }

    @Transactional
    public void requestDocument(Long id, RequestDocumentCommand command) {
        LeaveRequest request = leaveRequestRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Leave request not found"));
        LeaveRequestStatus previousStatus = request.getStatus();
        request.setStatus(LeaveRequestStatus.AWAITING_DOCUMENT);
        request.setFinalDecision(FinalDecision.AWAITING_DOCUMENT);
        request.setDecisionReason(command.message());
        leaveRequestRepository.save(request);
        recordAudit(request, "hr", "request-document", previousStatus.name(), request.getStatus().name(), command.message());
        notificationService.sendDecisionEmail(request, command.message());
    }

    @Transactional(readOnly = true)
    public LeaveBalanceView getBalances(Long employeeId) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new EntityNotFoundException("Employee not found"));
        List<LeaveBalanceView.BalanceItem> balances = leaveBalanceRepository.findAll().stream()
                .filter(balance -> balance.getEmployee().getId().equals(employee.getId()))
                .map(balance -> new LeaveBalanceView.BalanceItem(balance.getLeaveType(), balance.getBalanceDays(), balance.getAsOfDate()))
                .toList();
        return new LeaveBalanceView(employeeId, balances);
    }

    private void applyAnalysis(LeaveRequest request, AgentAnalysisResponse response) {
        request.setRequesterName(firstNonBlank(response.requesterName(), request.getRequesterName()));
        request.setLeaveType(response.leaveType());
        request.setReason(response.reason());
        request.setRequestedStartDate(response.requestedStartDate());
        request.setRequestedEndDate(response.requestedEndDate());
        request.setRequestedDays(response.requestedDays());

        if (request.getEmployee() == null && request.getRequesterName() != null) {
            resolveEmployee(request.getRequesterEmail(), request.getRequesterName()).ifPresent(request::setEmployee);
        }

        BigDecimal balance = currentBalance(request.getEmployee(), request.getLeaveType());
        LeavePolicyService.PolicyOutcome outcome = leavePolicyService.evaluate(request, response, balance);

        request.setRequiresDocument(outcome.requiresDocument());
        request.setCurrentBalanceDays(outcome.currentBalance());
        request.setStatus(outcome.status());
        request.setFinalDecision(outcome.finalDecision());
        request.setDecisionReason(outcome.reason());
        request.setDecidedAt(OffsetDateTime.now());

        AgentAnalysisResponse.DocumentCheck doc = response.documentCheck();
        List<LeaveDocument> documents = request.getDocuments();
        if (!documents.isEmpty() && doc != null) {
            LeaveDocument document = documents.getFirst();
            document.setReviewedByAgent(true);
            document.setDocumentType(doc.documentType());
            document.setExtractedSubjectName(doc.extractedSubjectName());
            document.setExtractedDocumentDate(doc.extractedDocumentDate());
            document.setValidationNotes(doc.notes());
            document.setValidationStatus(doc.valid() ? ValidationStatus.VALID : ValidationStatus.INVALID);
            leaveDocumentRepository.save(document);
        } else if (outcome.requiresDocument() && documents.isEmpty()) {
            LeaveDocument missing = new LeaveDocument();
            missing.setLeaveRequest(request);
            missing.setFileName("missing-document");
            missing.setMimeType("application/octet-stream");
            missing.setStorageKey("missing");
            missing.setValidationStatus(ValidationStatus.MISSING);
            missing.setValidationNotes("No required supporting document was attached.");
            leaveDocumentRepository.save(missing);
            request.getDocuments().add(missing);
        }

        leaveRequestRepository.save(request);
        recordAudit(request, "system", "policy-decision", LeaveRequestStatus.ANALYZING.name(), request.getStatus().name(), outcome.reason());
        notificationService.sendDecisionEmail(request, buildDecisionMessage(request));
        request.setRepliedAt(OffsetDateTime.now());
        leaveRequestRepository.save(request);
    }

    private AgentAnalysisRequest buildAgentRequest(LeaveRequest request) {
        List<AgentAnalysisRequest.Attachment> attachments = new ArrayList<>();
        for (LeaveDocument document : request.getDocuments()) {
            if (!"missing".equals(document.getStorageKey())) {
                attachments.add(new AgentAnalysisRequest.Attachment(
                        document.getFileName(),
                        document.getMimeType(),
                        storageService.readAsBase64(document.getStorageKey())
                ));
            }
        }

        List<AgentAnalysisRequest.LeaveBalanceItem> balances = new ArrayList<>();
        if (request.getEmployee() != null) {
            leaveBalanceRepository.findTopByEmployeeIdAndLeaveTypeOrderByAsOfDateDesc(request.getEmployee().getId(), "annual")
                    .ifPresent(balance -> balances.add(new AgentAnalysisRequest.LeaveBalanceItem(balance.getLeaveType(), balance.getBalanceDays())));
            leaveBalanceRepository.findTopByEmployeeIdAndLeaveTypeOrderByAsOfDateDesc(request.getEmployee().getId(), "sick")
                    .ifPresent(balance -> balances.add(new AgentAnalysisRequest.LeaveBalanceItem(balance.getLeaveType(), balance.getBalanceDays())));
            leaveBalanceRepository.findTopByEmployeeIdAndLeaveTypeOrderByAsOfDateDesc(request.getEmployee().getId(), "family")
                    .ifPresent(balance -> balances.add(new AgentAnalysisRequest.LeaveBalanceItem(balance.getLeaveType(), balance.getBalanceDays())));
        }

        return new AgentAnalysisRequest(
                request.getRequestRef(),
                new AgentAnalysisRequest.Requester(
                        request.getEmployee() == null ? null : String.valueOf(request.getEmployee().getId()),
                        request.getRequesterName(),
                        request.getRequesterEmail()
                ),
                new AgentAnalysisRequest.Message(request.getEmailSubject(), request.getRawBody()),
                attachments,
                new AgentAnalysisRequest.PolicyContext(balances)
        );
    }

    private Optional<Employee> resolveEmployee(String email, String name) {
        Optional<Employee> byEmail = employeeRepository.findByEmailIgnoreCase(email);
        if (byEmail.isPresent()) {
            return byEmail;
        }
        if (name == null || name.isBlank()) {
            return Optional.empty();
        }
        return employeeRepository.findByFullNameIgnoreCase(name);
    }

    private BigDecimal currentBalance(Employee employee, String leaveType) {
        if (employee == null || leaveType == null || leaveType.isBlank()) {
            return null;
        }
        return leaveBalanceRepository.findTopByEmployeeIdAndLeaveTypeOrderByAsOfDateDesc(employee.getId(), leaveType.toLowerCase())
                .map(LeaveBalance::getBalanceDays)
                .orElse(BigDecimal.ZERO);
    }

    private void recordAudit(LeaveRequest request, String actorType, String action, String previousStatus, String newStatus, String notes) {
        LeaveDecisionAudit audit = new LeaveDecisionAudit();
        audit.setLeaveRequest(request);
        audit.setActorType(actorType);
        audit.setAction(action);
        audit.setPreviousStatus(previousStatus);
        audit.setNewStatus(newStatus);
        audit.setNotes(notes);
        auditRepository.save(audit);
    }

    private LeaveRequestSummaryDto mapSummary(LeaveRequest request) {
        return new LeaveRequestSummaryDto(
                request.getId(),
                request.getRequestRef(),
                request.getRequesterName(),
                request.getRequesterEmail(),
                request.getLeaveType(),
                request.getRequestedStartDate(),
                request.getRequestedEndDate(),
                request.getRequestedDays(),
                request.getStatus(),
                request.getFinalDecision(),
                request.isRequiresDocument(),
                request.getReceivedAt()
        );
    }

    private LeaveRequestDetailDto mapDetail(LeaveRequest request) {
        List<LeaveDocumentDto> documents = request.getDocuments().stream()
                .map(document -> new LeaveDocumentDto(
                        document.getId(),
                        document.getFileName(),
                        document.getMimeType(),
                        document.getDocumentType(),
                        document.getValidationStatus(),
                        document.getValidationNotes(),
                        document.getExtractedSubjectName(),
                        document.getExtractedDocumentDate()
                ))
                .toList();

        AgentRunDto latestAgentRun = agentRunRepository.findTopByLeaveRequestIdOrderByCreatedAtDesc(request.getId())
                .map(run -> new AgentRunDto(run.getId(), run.getAgentName(), run.getModelName(), run.getStatus(),
                        run.getRecommendationStatus(), run.getConfidenceScore(), run.getResponsePayload()))
                .orElse(null);

        List<AuditEventDto> auditTrail = auditRepository.findByLeaveRequestIdOrderByCreatedAtAsc(request.getId()).stream()
                .map(item -> new AuditEventDto(item.getActorType(), item.getActorId(), item.getAction(),
                        item.getPreviousStatus(), item.getNewStatus(), item.getNotes(), item.getCreatedAt()))
                .toList();

        return new LeaveRequestDetailDto(
                request.getId(),
                request.getRequestRef(),
                request.getRequesterName(),
                request.getRequesterEmail(),
                request.getLeaveType(),
                request.getRequestedStartDate(),
                request.getRequestedEndDate(),
                request.getRequestedDays(),
                request.getStatus(),
                request.getFinalDecision(),
                request.isRequiresDocument(),
                request.getReceivedAt(),
                request.getReason(),
                request.getRawBody(),
                request.getDecisionReason(),
                request.getCurrentBalanceDays(),
                documents,
                latestAgentRun,
                auditTrail
        );
    }

    private String buildDecisionMessage(LeaveRequest request) {
        return """
                Request %s

                Status: %s
                Leave type: %s
                Requested days: %s
                Reason: %s
                Decision note: %s
                """.formatted(
                request.getRequestRef(),
                request.getStatus(),
                firstNonBlank(request.getLeaveType(), "unknown"),
                request.getRequestedDays() == null ? "unknown" : request.getRequestedDays(),
                firstNonBlank(request.getReason(), "not provided"),
                firstNonBlank(request.getDecisionReason(), "no note")
        );
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize JSON payload", e);
        }
    }

    private String firstNonBlank(String preferred, String fallback) {
        return preferred != null && !preferred.isBlank() ? preferred : fallback;
    }
}
