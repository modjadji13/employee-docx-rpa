package com.example.leave.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import java.util.List;

public record InboundEmailRequest(
        @Email @NotBlank String senderEmail,
        String senderName,
        String sourceMessageId,
        @NotBlank String subject,
        @NotBlank String body,
        @Valid List<InboundAttachmentDto> attachments
) {
}

