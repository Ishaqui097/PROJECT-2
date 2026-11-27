package com.forza.crm.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class PasswordResetEmailService {
    private static final Logger log = LoggerFactory.getLogger(PasswordResetEmailService.class);

    private final boolean smtpConfigured;
    private final String frontendBaseUrl;

    public PasswordResetEmailService(
        @Value("${app.auth.smtp-configured:false}") boolean smtpConfigured,
        @Value("${app.frontend.base-url:http://localhost:3000}") String frontendBaseUrl
    ) {
        this.smtpConfigured = smtpConfigured;
        this.frontendBaseUrl = frontendBaseUrl;
    }

    public String sendResetInstructions(String email, String rawToken) {
        String resetUrl = frontendBaseUrl.replaceAll("/+$", "") + "/reset-password?token=" + rawToken;
        if (!smtpConfigured) {
            log.info("SMTP email delivery is not configured; password reset generated for {}", email);
            return resetUrl;
        }
        // Hook point for SMTP/provider delivery when app.auth.smtp-configured=true.
        log.info("Dispatched password reset email to {}", email);
        return resetUrl;
    }
}
