package com.forza.crm.marketing;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "marketing_sms_deliveries")
public class MarketingSmsDelivery {
    @Id private UUID id;
    @Column(name = "organization_id", nullable = false) private UUID organizationId;
    @Column(name = "sms_campaign_id", nullable = false) private UUID smsCampaignId;
    @Column(name = "recipient_phone", nullable = false, length = 40) private String recipientPhone;
    @Column(name = "recipient_name", length = 180) private String recipientName;
    @Column(name = "contact_id") private UUID contactId;
    @Column(name = "lead_id") private UUID leadId;
    @Column(nullable = false, length = 40) private String status;
    @Column(name = "error_message", length = 500) private String errorMessage;
    @Column(name = "sent_at") private Instant sentAt;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;

    protected MarketingSmsDelivery() {}

    public MarketingSmsDelivery(UUID id, UUID organizationId, UUID smsCampaignId, String recipientPhone,
                                String recipientName, UUID contactId, UUID leadId, String status,
                                String errorMessage, Instant sentAt) {
        this.id = id;
        this.organizationId = organizationId;
        this.smsCampaignId = smsCampaignId;
        this.recipientPhone = recipientPhone;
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
    public UUID getSmsCampaignId() { return smsCampaignId; }
    public String getRecipientPhone() { return recipientPhone; }
    public String getRecipientName() { return recipientName; }
    public UUID getContactId() { return contactId; }
    public UUID getLeadId() { return leadId; }
    public String getStatus() { return status; }
    public String getErrorMessage() { return errorMessage; }
    public Instant getSentAt() { return sentAt; }
    public Instant getCreatedAt() { return createdAt; }
}
