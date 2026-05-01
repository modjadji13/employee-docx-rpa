package com.example.leave.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "leave.policy")
public record LeavePolicyProperties(int sickNoteThresholdDays, boolean familyDocumentRequired) {
}

