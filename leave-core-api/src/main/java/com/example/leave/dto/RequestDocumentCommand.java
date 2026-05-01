package com.example.leave.dto;

import jakarta.validation.constraints.NotBlank;

public record RequestDocumentCommand(@NotBlank String message) {
}

