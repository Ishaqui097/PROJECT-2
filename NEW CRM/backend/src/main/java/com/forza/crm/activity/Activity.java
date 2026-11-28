package com.forza.crm.activity;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "activities")
public class Activity {
    @Id private UUID id;
    @Column(name = "organization_id", nullable = false) private UUID organizationId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private ActivityType type;
    @Column(nullable = false, length = 180) private String subject;
    @Column(length = 4000) private String description;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private ActivityStatus status;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private ActivityPriority priority;
    @Column(name = "due_at") private Instant dueAt;
    @Column(name = "completed_at") private Instant completedAt;
    @Column(name = "owner_subject", length = 255) private String ownerSubject;
    @Column(name = "contact_id") private UUID contactId;
    @Column(name = "company_id") private UUID companyId;
    @Column(name = "lead_id") private UUID leadId;
    @Column(name = "deal_id") private UUID dealId;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected Activity() {}

    public Activity(UUID id, UUID organizationId, ActivityType type, String subject, String description,
                    ActivityStatus status, ActivityPriority priority, Instant dueAt, String ownerSubject,
                    UUID contactId, UUID companyId, UUID leadId, UUID dealId) {
        this.id = id;
        this.organizationId = organizationId;
        this.type = type;
        this.subject = subject;
        this.description = description;
        this.status = status;
        this.priority = priority;
        this.dueAt = dueAt;
        this.completedAt = status == ActivityStatus.COMPLETED ? Instant.now() : null;
        this.ownerSubject = ownerSubject;
        this.contactId = contactId;
        this.companyId = companyId;
        this.leadId = leadId;
        this.dealId = dealId;
    }

    @PrePersist void onCreate() { Instant now = Instant.now(); createdAt = now; updatedAt = now; }
    @PreUpdate void onUpdate() { updatedAt = Instant.now(); }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public ActivityType getType() { return type; }
    public String getSubject() { return subject; }
    public String getDescription() { return description; }
    public ActivityStatus getStatus() { return status; }
    public ActivityPriority getPriority() { return priority; }
    public Instant getDueAt() { return dueAt; }
    public Instant getCompletedAt() { return completedAt; }
    public String getOwnerSubject() { return ownerSubject; }
    public UUID getContactId() { return contactId; }
    public UUID getCompanyId() { return companyId; }
    public UUID getLeadId() { return leadId; }
    public UUID getDealId() { return dealId; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void update(ActivityType type, String subject, String description, ActivityStatus status,
                       ActivityPriority priority, Instant dueAt, String ownerSubject,
                       UUID contactId, UUID companyId, UUID leadId, UUID dealId) {
        this.type = type;
        this.subject = subject;
        this.description = description;
        this.status = status;
        this.priority = priority;
        this.dueAt = dueAt;
        if (status == ActivityStatus.COMPLETED && this.completedAt == null) {
            this.completedAt = Instant.now();
        } else if (status != ActivityStatus.COMPLETED) {
            this.completedAt = null;
        }
        this.ownerSubject = ownerSubject;
        this.contactId = contactId;
        this.companyId = companyId;
        this.leadId = leadId;
        this.dealId = dealId;
    }

    public void markCompleted() {
        this.status = ActivityStatus.COMPLETED;
        this.completedAt = Instant.now();
    }
}
