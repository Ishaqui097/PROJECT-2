package com.forza.crm.workflow;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "crm_workflow_runs")
public class CrmWorkflowRun {
    @Id private UUID id;
    @Column(name = "organization_id", nullable = false) private UUID organizationId;
    @Column(name = "workflow_id", nullable = false) private UUID workflowId;
    @Column(name = "trigger_type", nullable = false, length = 60) private String triggerType;
    @Column(name = "target_entity", nullable = false, length = 40) private String targetEntity;
    @Column(name = "target_id", nullable = false) private UUID targetId;
    @Column(nullable = false, length = 30) private String status;
    @Column(nullable = false, length = 500) private String message;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;

    protected CrmWorkflowRun() {}

    public CrmWorkflowRun(UUID id, UUID organizationId, UUID workflowId, String triggerType,
                          String targetEntity, UUID targetId, String status, String message) {
        this.id = id;
        this.organizationId = organizationId;
        this.workflowId = workflowId;
        this.triggerType = triggerType;
        this.targetEntity = targetEntity;
        this.targetId = targetId;
        this.status = status;
        this.message = message;
    }

    @PrePersist void onCreate() { if (createdAt == null) createdAt = Instant.now(); }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public UUID getWorkflowId() { return workflowId; }
    public String getTriggerType() { return triggerType; }
    public String getTargetEntity() { return targetEntity; }
    public UUID getTargetId() { return targetId; }
    public String getStatus() { return status; }
    public String getMessage() { return message; }
    public Instant getCreatedAt() { return createdAt; }
}
