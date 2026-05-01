package com.example.leave.dto;

import com.example.leave.model.ValidationStatus;

import java.time.LocalDate;

public record LeaveDocumentDto(
        Long id,
        String fileName,
        String mimeType,
        String documentType,
        ValidationStatus validationStatus,
        String validationNotes,
        String extractedSubjectName,
        LocalDate extractedDocumentDate
) {
}

