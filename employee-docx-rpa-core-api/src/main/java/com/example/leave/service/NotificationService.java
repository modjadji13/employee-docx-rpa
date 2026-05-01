package com.example.leave.service;

import com.example.leave.model.LeaveRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final JavaMailSender mailSender;
    private final Environment environment;

    public void sendDecisionEmail(LeaveRequest request, String message) {
        String host = environment.getProperty("spring.mail.host", "");
        if (host.isBlank() || "localhost".equalsIgnoreCase(host)) {
            log.info("Email stub to {}: {}", request.getRequesterEmail(), message);
            return;
        }

        try {
            SimpleMailMessage mail = new SimpleMailMessage();
            mail.setTo(request.getRequesterEmail());
            mail.setSubject("Leave request update - " + request.getRequestRef());
            mail.setText(message);
            mailSender.send(mail);
        } catch (Exception ex) {
            log.warn("Failed to send email for request {}: {}", request.getRequestRef(), ex.getMessage());
        }
    }
}

