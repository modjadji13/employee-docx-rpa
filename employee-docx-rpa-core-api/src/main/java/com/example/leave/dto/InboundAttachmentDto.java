package com.example.leave.dto;

import jakarta.validation.constraints.NotBlank;

public record InboundAttachmentDto(
        @NotBlank String fileName,
        @NotBlank String mimeType,
        @NotBlank String base64
) {
}

