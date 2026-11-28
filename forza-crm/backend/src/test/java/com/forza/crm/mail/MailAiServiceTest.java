package com.forza.crm.mail;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.forza.crm.ai.AiProviderClient;
import com.forza.crm.contact.ContactRepository;
import com.forza.crm.security.TenantContext;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class MailAiServiceTest {
    private MailService mail;
    private ContactRepository contacts;
    private AiProviderClient ai;
    private MailAuditService audit;
    private MailAiService service;
    private TenantContext tenant;
    private MailDtos.MessageResponse message;

    @BeforeEach
    void setUp() {
        mail = mock(MailService.class);
        contacts = mock(ContactRepository.class);
        ai = mock(AiProviderClient.class);
        audit = mock(MailAuditService.class);
        service = new MailAiService(mail, contacts, ai, audit);
        tenant = new TenantContext(UUID.randomUUID(), "owner-1", "OWNER");
        message = new MailDtos.MessageResponse(UUID.randomUUID(), UUID.randomUUID(), "owner@example.test", "remote-1", "thread-1",
            MailFolder.INBOX, "Pricing question", "Buyer", "buyer@example.test", List.of(), List.of(), Instant.now(),
            "Could you send the proposal?", false, false, false, null, null, null, null);
        when(ai.isConfigured()).thenReturn(true);
        when(mail.get(tenant, message.id())).thenReturn(message);
    }

    @Test
    void draftsFromTenantScopedMessageAndLeavesSendingToTheUser() {
        UUID auditId = UUID.randomUUID();
        when(audit.attempt(tenant, message.accountId(), "AI_MAIL_DRAFT_REPLY")).thenReturn(auditId);
        when(ai.generate(anyString(), anyString())).thenReturn("Thanks. I will send the proposal shortly.");

        MailDtos.AiResponse result = service.assist(tenant, new MailDtos.AiRequest(message.id(), MailDtos.AiAction.DRAFT_REPLY));

        assertThat(result.content()).contains("proposal");
        assertThat(result.configured()).isTrue();
        verify(mail).get(tenant, message.id());
        verify(audit).outcome(auditId, "SUCCESS");
    }

    @Test
    void doesNotSendEmailWhenAiIsNotConfigured() {
        when(ai.isConfigured()).thenReturn(false);

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> service.assist(tenant,
            new MailDtos.AiRequest(message.id(), MailDtos.AiAction.SUMMARY)))
            .isInstanceOf(ResponseStatusException.class)
            .hasMessageContaining("not configured");

        org.mockito.Mockito.verifyNoInteractions(mail, audit);
    }
}
