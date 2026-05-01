package com.example.leave.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "leave.storage")
public record LeaveStorageProperties(String root) {
}

