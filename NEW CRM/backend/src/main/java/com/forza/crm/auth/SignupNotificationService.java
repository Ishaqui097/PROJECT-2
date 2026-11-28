package com.forza.crm.auth;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import com.forza.crm.user.AppUser;
import com.forza.crm.user.AppUserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class SignupNotificationService {
    private static final Logger log = LoggerFactory.getLogger(SignupNotificationService.class);
    private static final DateTimeFormatter TIMESTAMP_FORMAT =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss 'UTC'").withZone(ZoneOffset.UTC);

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final AppUserRepository users;
    private final boolean enabled;
    private final String smtpHost;
    private final String recipient;
    private final String fromAddress;

    public SignupNotificationService(
        ObjectProvider<JavaMailSender> mailSenderProvider,
        AppUserRepository users,
        @Value("${app.notifications.enabled:true}") boolean enabled,
        @Value("${spring.mail.host:}") String smtpHost,
        @Value("${app.notifications.signup-recipient:syedkareem097@gmail.com}") String recipient,
        @Value("${app.notifications.from-address:no-reply@forza-crm.local}") String fromAddress
    ) {
        this.mailSenderProvider = mailSenderProvider;
        this.users = users;
        this.enabled = enabled;
        this.smtpHost = smtpHost == null ? "" : smtpHost.trim();
        this.recipient = recipient == null || recipient.isBlank() ? "syedkareem097@gmail.com" : recipient.trim();
        this.fromAddress = fromAddress == null || fromAddress.isBlank() ? "no-reply@forza-crm.local" : fromAddress.trim();
    }

    public boolean isConfigured() {
        return enabled && !smtpHost.isEmpty() && mailSenderProvider.getIfAvailable() != null;
    }

    public void notifyNewSignup(AppUser user, String organizationName) {
        if (!enabled || user == null || user.getSignupNotifiedAt() != null) {
            return;
        }
        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (smtpHost.isEmpty() || mailSender == null) {
            log.info(
                "Signup notification skipped (SMTP_HOST not configured). New user registered: {} <{}>",
                user.getDisplayName(),
                user.getEmail()
            );
            return;
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromAddress);
            message.setTo(recipient);
            message.setSubject("New User Signup — FORZA-CRM");
            message.setText(buildBody(user, organizationName));
            mailSender.send(message);

            user.markSignupNotified();
            users.save(user);
            log.info("Dispatched new user signup notification to {} for user {}", recipient, user.getEmail());
        } catch (Exception ex) {
            log.error("Failed to send signup notification email to {} for user {}: {}", recipient, user.getEmail(), ex.getMessage());
        }
    }

    static String buildBody(AppUser user, String organizationName) {
        String fullName = user.getDisplayName() != null && !user.getDisplayName().isBlank()
            ? user.getDisplayName()
            : ((user.getFirstName() != null ? user.getFirstName() : "") + " " + (user.getLastName() != null ? user.getLastName() : "")).trim();
        String orgText = organizationName != null && !organizationName.isBlank()
            ? organizationName.trim()
            : "Pending workspace onboarding";
        Instant registeredAt = user.getCreatedAt() != null ? user.getCreatedAt() : Instant.now();

        return """
            A new user has successfully registered on FORZA-CRM.

            Registration details:
            Name: %s
            Email: %s
            Workspace/Organization: %s
            Registered At: %s
            Source: Self-service registration (/signup)

            This is an automated signup notification from FORZA-CRM.
            """.formatted(fullName, user.getEmail(), orgText, TIMESTAMP_FORMAT.format(registeredAt));
    }
}
