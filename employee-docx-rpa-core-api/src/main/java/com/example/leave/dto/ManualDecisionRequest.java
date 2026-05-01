package com.example.leave.dto;

import com.example.leave.model.FinalDecision;
import jakarta.validation.constraints.NotNull;

public record ManualDecisionRequest(
        @NotNull FinalDecision decision,
        String notes
) {
}

