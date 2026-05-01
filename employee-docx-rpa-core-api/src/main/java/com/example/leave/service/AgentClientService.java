package com.example.leave.service;

import com.example.leave.dto.AgentAnalysisRequest;
import com.example.leave.dto.AgentAnalysisResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
@RequiredArgsConstructor
public class AgentClientService {

    private final RestClient restClient;

    public AgentAnalysisResponse analyze(AgentAnalysisRequest request) {
        return restClient.post()
                .uri("/internal/agent/leave-analysis")
                .body(request)
                .retrieve()
                .body(AgentAnalysisResponse.class);
    }
}

