package com.forza.crm.marketing;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "marketing_events")
public class MarketingEvent {
    @Id private UUID id;
    @Column(name = "organization_id", nullable = false) private UUID organizationId;
    @Column(name = "campaign_id") private UUID campaignId;
    @Column(nullable = false, length = 180) private String title;
    @Column(name = "event_type", nullable = false, length = 30) private String eventType;
    @Column(nullable = false, length = 30) private String status;
    @Column(name = "starts_at", nullable = false) private Instant startsAt;
    @Column(name = "ends_at") private Instant endsAt;
    @Column(name = "location_or_url", length = 500) private String locationOrUrl;
    @Column private Integer capacity;
    @Column(name = "owner_subject", length = 255) private String ownerSubject;
    @Column(length = 4000) private String description;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected MarketingEvent() {}

    public MarketingEvent(UUID id, UUID organizationId, UUID campaignId, String title, String eventType, String status,
                          Instant startsAt, Instant endsAt, String locationOrUrl, Integer capacity,
                          String ownerSubject, String description) {
        this.id = id;
        this.organizationId = organizationId;
        this.campaignId = campaignId;
        this.title = title;
        this.eventType = eventType;
        this.status = status;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.locationOrUrl = locationOrUrl;
        this.capacity = capacity;
        this.ownerSubject = ownerSubject;
        this.description = description;
    }

    @PrePersist void onCreate() { Instant now = Instant.now(); createdAt = now; updatedAt = now; }
    @PreUpdate void onUpdate() { updatedAt = Instant.now(); }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public UUID getCampaignId() { return campaignId; }
    public String getTitle() { return title; }
    public String getEventType() { return eventType; }
    public String getStatus() { return status; }
    public Instant getStartsAt() { return startsAt; }
    public Instant getEndsAt() { return endsAt; }
    public String getLocationOrUrl() { return locationOrUrl; }
    public Integer getCapacity() { return capacity; }
    public String getOwnerSubject() { return ownerSubject; }
    public String getDescription() { return description; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
