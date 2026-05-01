package com.example.leave.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "leave.agent")
public record LeaveAgentProperties(String baseUrl) {
}

