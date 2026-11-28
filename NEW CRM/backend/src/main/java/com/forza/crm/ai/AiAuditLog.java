package com.forza.crm.ai;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "ai_audit_logs")
public class AiAuditLog {
    @Id private UUID id;
    @Column(name = "organization_id", nullable = false) private UUID organizationId;
    @Column(name = "actor_subject", nullable = false, length = 255) private String actorSubject;
    @Column(nullable = false, length = 2000) private String prompt;
    @Column(name = "tools_used", length = 500) private String toolsUsed;
    @Column(name = "action_executed", length = 120) private String actionExecuted;
    @Column(nullable = false, length = 60) private String provider;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;

    protected AiAuditLog() {}

    public AiAuditLog(UUID id, UUID organizationId, String actorSubject, String prompt,
                      String toolsUsed, String actionExecuted, String provider) {
        this.id = id;
        this.organizationId = organizationId;
        this.actorSubject = actorSubject;
        this.prompt = prompt;
        this.toolsUsed = toolsUsed;
        this.actionExecuted = actionExecuted;
        this.provider = provider;
    }

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public String getActorSubject() { return actorSubject; }
    public String getPrompt() { return prompt; }
    public String getToolsUsed() { return toolsUsed; }
    public String getActionExecuted() { return actionExecuted; }
    public String getProvider() { return provider; }
    public Instant getCreatedAt() { return createdAt; }
}
