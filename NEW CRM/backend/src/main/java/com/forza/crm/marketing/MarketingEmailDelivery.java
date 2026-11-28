package com.forza.crm.marketing;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "marketing_email_deliveries")
public class MarketingEmailDelivery {
    @Id private UUID id;
    @Column(name = "organization_id", nullable = false) private UUID organizationId;
    @Column(name = "email_campaign_id", nullable = false) private UUID emailCampaignId;
    @Column(name = "recipient_email", nullable = false, length = 320) private String recipientEmail;
    @Column(name = "recipient_name", length = 180) private String recipientName;
    @Column(name = "contact_id") private UUID contactId;
    @Column(name = "lead_id") private UUID leadId;
    @Column(nullable = false, length = 40) private String status;
    @Column(name = "error_message", length = 500) private String errorMessage;
    @Column(name = "sent_at") private Instant sentAt;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;

    protected MarketingEmailDelivery() {}

    public MarketingEmailDelivery(UUID id, UUID organizationId, UUID emailCampaignId, String recipientEmail,
                                  String recipientName, UUID contactId, UUID leadId, String status,
                                  String errorMessage, Instant sentAt) {
        this.id = id;
        this.organizationId = organizationId;
        this.emailCampaignId = emailCampaignId;
        this.recipientEmail = recipientEmail;
        this.recipientName = recipientName;
        this.contactId = contactId;
        this.leadId = leadId;
        this.status = status;
        this.errorMessage = errorMessage;
        this.sentAt = sentAt;
    }

    @PrePersist void onCreate() { createdAt = Instant.now(); }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public UUID getEmailCampaignId() { return emailCampaignId; }
    public String getRecipientEmail() { return recipientEmail; }
    public String getRecipientName() { return recipientName; }
    public UUID getContactId() { return contactId; }
    public UUID getLeadId() { return leadId; }
    public String getStatus() { return status; }
    public String getErrorMessage() { return errorMessage; }
    public Instant getSentAt() { return sentAt; }
    public Instant getCreatedAt() { return createdAt; }
}
