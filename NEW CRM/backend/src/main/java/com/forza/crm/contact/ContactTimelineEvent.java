package com.forza.crm.contact;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "contact_timeline_events")
public class ContactTimelineEvent {
    @Id private UUID id;
    @Column(name = "organization_id", nullable = false) private UUID organizationId;
    @Column(name = "contact_id", nullable = false) private UUID contactId;
    @Column(name = "event_type", nullable = false, length = 40) private String eventType;
    @Column(nullable = false, length = 500) private String summary;
    @Column(name = "actor_subject", length = 255) private String actorSubject;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;

    protected ContactTimelineEvent() {}

    public ContactTimelineEvent(UUID id, UUID organizationId, UUID contactId, String eventType, String summary, String actorSubject) {
        this.id = id;
        this.organizationId = organizationId;
        this.contactId = contactId;
        this.eventType = eventType;
        this.summary = summary;
        this.actorSubject = actorSubject;
    }

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public UUID getContactId() { return contactId; }
    public String getEventType() { return eventType; }
    public String getSummary() { return summary; }
    public String getActorSubject() { return actorSubject; }
    public Instant getCreatedAt() { return createdAt; }
}
