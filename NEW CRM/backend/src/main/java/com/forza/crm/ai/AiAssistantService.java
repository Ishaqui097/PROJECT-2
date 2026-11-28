package com.forza.crm.ai;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import com.forza.crm.ai.AiCrmToolsService.CrmContextSnapshot;
import com.forza.crm.ai.AiDtos.AiChatRequest;
import com.forza.crm.ai.AiDtos.AiChatResponse;
import com.forza.crm.ai.AiDtos.AiCreatedRecord;
import com.forza.crm.ai.AiDtos.AiStatusResponse;
import com.forza.crm.security.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AiAssistantService {
    private static final String SYSTEM_PROMPT = """
        You are FORZA AI, the embedded CRM assistant inside FORZA-CRM.
        Use ONLY the real workspace CRM data provided in the context below.
        Never fabricate contacts, companies, leads, metrics, or customer interactions.
        If data is missing, state that clearly and suggest the next actionable step in FORZA-CRM.
        Keep responses concise, structured, and action-oriented.
        """;

    private final AiCrmToolsService toolsService;
    private final AiProviderClient providerClient;
    private final AiAuditLogRepository auditLogs;

    public AiAssistantService(AiCrmToolsService toolsService, AiProviderClient providerClient, AiAuditLogRepository auditLogs) {
        this.toolsService = toolsService;
        this.providerClient = providerClient;
        this.auditLogs = auditLogs;
    }

    public AiStatusResponse status() {
        return new AiStatusResponse(providerClient.isConfigured(), providerClient.getProvider(), providerClient.getModel());
    }

    @Transactional
    public AiChatResponse chat(TenantContext tenant, AiChatRequest request) {
        List<String> toolsUsed = new ArrayList<>();
        AiCreatedRecord createdRecord = null;
        String actionExecuted = null;

        if (request.action() != null) {
            createdRecord = toolsService.executeAction(tenant, request.action());
            if (createdRecord != null) {
                actionExecuted = request.action().type();
                toolsUsed.add("action:" + actionExecuted.toLowerCase());
            }
        }

        CrmContextSnapshot snapshot = toolsService.gatherContext(tenant, request.message(), request.contextType(), request.contextId());
        toolsUsed.addAll(snapshot.toolsUsed());

        String reply;
        boolean configured = providerClient.isConfigured();
        String activeProvider = configured ? providerClient.getProvider() : "crm-tools-grounded";

        if (createdRecord != null) {
            reply = "Created " + createdRecord.type() + " **" + createdRecord.label() + "** in your workspace.";
        } else if (configured) {
            try {
                String groundedPrompt = "LIVE CRM CONTEXT:\n" + snapshot.summaryText() + "\n\nUSER QUESTION:\n" + request.message();
                reply = providerClient.generate(SYSTEM_PROMPT, groundedPrompt);
                if (reply.isBlank()) {
                    reply = buildGroundedFallback(snapshot, true);
                }
            } catch (Exception ex) {
                reply = "AI provider is temporarily unavailable (" + ex.getMessage() + "). Here is the live data from your CRM:\n\n"
                    + snapshot.summaryText();
            }
        } else {
            reply = buildGroundedFallback(snapshot, false);
        }

        auditLogs.save(new AiAuditLog(
            UUID.randomUUID(),
            tenant.organizationId(),
            tenant.subject(),
            request.message().trim(),
            String.join(",", toolsUsed),
            actionExecuted,
            activeProvider
        ));

        return new AiChatResponse(
            reply,
            configured,
            activeProvider,
            configured ? providerClient.getModel() : "backend-tools",
            toolsUsed,
            createdRecord
        );
    }

    private static String buildGroundedFallback(CrmContextSnapshot snapshot, boolean providerConfigured) {
        String prefix = providerConfigured
            ? "Here is the live CRM summary for your workspace:\n\n"
            : "External LLM provider is not configured (set `AI_API_KEY` on the backend to enable generative answers). Here is the live data retrieved from your CRM tools:\n\n";
        return prefix + snapshot.summaryText();
    }
}
