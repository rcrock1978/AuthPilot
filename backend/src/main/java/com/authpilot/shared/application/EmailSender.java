package com.authpilot.shared.application;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class EmailSender {

    @Value("${authpilot.notification.smtp.enabled:true}")
    private boolean enabled;

    public void send(UUID userId, String subject, String body) {
        if (!enabled) return;
        // Production: SMTP / Azure Communication Services. Local: mailcatcher on :1025.
        // No PHI in the email body; PHI stays in the in-app inbox.
        System.out.printf("email to %s: %s%n", userId, subject);
    }
}
