package com.forza.crm.workflow;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "crm_notifications")
public class CrmNotification {
    @Id private UUID id;
    @Column(name = "organization_id", nullable = false) private UUID organizationId;
    @Column(name = "recipient_subject", length = 255) private String recipientSubject;
    @Column(nullable = false, length = 180) private String title;
    @Column(nullable = false, length = 500) private String body;
    @Column(length = 255) private String href;
    @Column(name = "is_read", nullable = false) private boolean read;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;

    protected CrmNotification() {}

    public CrmNotification(UUID id, UUID organizationId, String recipientSubject, String title, String body, String href) {
        this.id = id;
        this.organizationId = organizationId;
        this.recipientSubject = recipientSubject;
        this.title = title;
        this.body = body;
        this.href = href;
        this.read = false;
    }

    @PrePersist void onCreate() { if (createdAt == null) createdAt = Instant.now(); }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public String getRecipientSubject() { return recipientSubject; }
    public String getTitle() { return title; }
    public String getBody() { return body; }
    public String getHref() { return href; }
    public boolean isRead() { return read; }
    public Instant getCreatedAt() { return createdAt; }

    public void markRead() { this.read = true; }
}
