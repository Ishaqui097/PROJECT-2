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
@Table(name = "marketing_event_registrations")
public class MarketingEventRegistration {
    @Id private UUID id;
    @Column(name = "organization_id", nullable = false) private UUID organizationId;
    @Column(name = "event_id", nullable = false) private UUID eventId;
    @Column(name = "contact_id") private UUID contactId;
    @Column(name = "lead_id") private UUID leadId;
    @Column(name = "attendee_name", nullable = false, length = 180) private String attendeeName;
    @Column(name = "attendee_email", nullable = false, length = 320) private String attendeeEmail;
    @Column(name = "company_name", length = 180) private String companyName;
    @Column(nullable = false, length = 30) private String status;
    @Column(name = "followup_task_created", nullable = false) private boolean followupTaskCreated;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected MarketingEventRegistration() {}

    public MarketingEventRegistration(UUID id, UUID organizationId, UUID eventId, UUID contactId, UUID leadId,
                                      String attendeeName, String attendeeEmail, String companyName, String status) {
        this.id = id;
        this.organizationId = organizationId;
        this.eventId = eventId;
        this.contactId = contactId;
        this.leadId = leadId;
        this.attendeeName = attendeeName;
        this.attendeeEmail = attendeeEmail;
        this.companyName = companyName;
        this.status = status;
        this.followupTaskCreated = false;
    }

    @PrePersist void onCreate() { Instant now = Instant.now(); createdAt = now; updatedAt = now; }
    @PreUpdate void onUpdate() { updatedAt = Instant.now(); }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public UUID getEventId() { return eventId; }
    public UUID getContactId() { return contactId; }
    public UUID getLeadId() { return leadId; }
    public String getAttendeeName() { return attendeeName; }
    public String getAttendeeEmail() { return attendeeEmail; }
    public String getCompanyName() { return companyName; }
    public String getStatus() { return status; }
    public boolean isFollowupTaskCreated() { return followupTaskCreated; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void setStatus(String status) { this.status = status; }
    public void setLeadId(UUID leadId) { this.leadId = leadId; }
    public void setFollowupTaskCreated(boolean followupTaskCreated) { this.followupTaskCreated = followupTaskCreated; }
}
