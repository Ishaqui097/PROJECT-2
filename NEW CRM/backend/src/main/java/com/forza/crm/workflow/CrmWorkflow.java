package com.forza.crm.workflow;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "crm_workflows")
public class CrmWorkflow {
    @Id private UUID id;
    @Column(name = "organization_id", nullable = false) private UUID organizationId;
    @Column(nullable = false, length = 160) private String name;
    @Column(name = "trigger_type", nullable = false, length = 60) private String triggerType;
    @Column(name = "condition_value", length = 120) private String conditionValue;
    @Column(name = "action_type", nullable = false, length = 60) private String actionType;
    @Column(name = "action_payload", nullable = false, length = 500) private String actionPayload;
    @Column(name = "is_active", nullable = false) private boolean active;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected CrmWorkflow() {}

    public CrmWorkflow(UUID id, UUID organizationId, String name, String triggerType, String conditionValue,
                       String actionType, String actionPayload, boolean active) {
        this.id = id;
        this.organizationId = organizationId;
        this.name = name;
        this.triggerType = triggerType;
        this.conditionValue = conditionValue;
        this.actionType = actionType;
        this.actionPayload = actionPayload;
        this.active = active;
    }

    @PrePersist void onCreate() { Instant now = Instant.now(); createdAt = now; updatedAt = now; }
    @PreUpdate void onUpdate() { updatedAt = Instant.now(); }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public String getName() { return name; }
    public String getTriggerType() { return triggerType; }
    public String getConditionValue() { return conditionValue; }
    public String getActionType() { return actionType; }
    public String getActionPayload() { return actionPayload; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }

    public void setActive(boolean active) { this.active = active; }
}
