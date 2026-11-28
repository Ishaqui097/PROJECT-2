package com.forza.crm.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;
import com.forza.crm.ai.AiCrmToolsService.CrmContextSnapshot;
import com.forza.crm.ai.AiDtos.AiActionRequest;
import com.forza.crm.ai.AiDtos.AiChatRequest;
import com.forza.crm.ai.AiDtos.AiChatResponse;
import com.forza.crm.ai.AiDtos.AiCreatedRecord;
import com.forza.crm.security.TenantContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AiAssistantServiceTest {
    AiCrmToolsService toolsService;
    AiProviderClient providerClient;
    AiAuditLogRepository auditLogs;
    AiAssistantService service;
    TenantContext tenant;

    @BeforeEach
    void setUp() {
        toolsService = mock(AiCrmToolsService.class);
        providerClient = mock(AiProviderClient.class);
        auditLogs = mock(AiAuditLogRepository.class);
        service = new AiAssistantService(toolsService, providerClient, auditLogs);
        tenant = new TenantContext(UUID.randomUUID(), "owner-1", "OWNER");
    }

    @Test
    void returnsGroundedCrmSummaryWhenProviderKeyIsNotConfigured() {
        when(providerClient.isConfigured()).thenReturn(false);
        when(providerClient.getProvider()).thenReturn("gemini");
        when(providerClient.getModel()).thenReturn("gemini-2.5-flash");
        when(toolsService.gatherContext(tenant, "Summarize workspace", null, null))
            .thenReturn(new CrmContextSnapshot("Workspace Totals: 2 contacts, 1 companies, 3 leads.", List.of("list_contacts", "list_companies", "list_leads"), 2, 1, 3));

        AiChatResponse response = service.chat(tenant, new AiChatRequest("Summarize workspace", null, null, null));

        assertThat(response.configured()).isFalse();
        assertThat(response.reply()).contains("Workspace Totals: 2 contacts, 1 companies, 3 leads.");
        assertThat(response.toolsUsed()).containsExactly("list_contacts", "list_companies", "list_leads");
        verify(auditLogs).save(any(AiAuditLog.class));
    }

    @Test
    void executesPermittedCreateLeadActionAndLogsAudit() {
        UUID leadId = UUID.randomUUID();
        AiActionRequest action = new AiActionRequest("CREATE_LEAD", "Neha", "Verma", "neha@acme.test", null, "Acme", "AI");
        when(toolsService.executeAction(tenant, action))
            .thenReturn(new AiCreatedRecord("lead", leadId, "Neha Verma", "/leads/" + leadId));
        when(toolsService.gatherContext(tenant, "Create lead Neha Verma", null, null))
            .thenReturn(new CrmContextSnapshot("Workspace Totals: 0 contacts, 0 companies, 1 leads.", List.of("list_leads"), 0, 0, 1));
        when(providerClient.isConfigured()).thenReturn(false);

        AiChatResponse response = service.chat(tenant, new AiChatRequest("Create lead Neha Verma", null, null, action));

        assertThat(response.createdRecord()).isNotNull();
        assertThat(response.createdRecord().label()).isEqualTo("Neha Verma");
        assertThat(response.toolsUsed()).contains("action:create_lead");
        verify(auditLogs).save(any(AiAuditLog.class));
    }
}
