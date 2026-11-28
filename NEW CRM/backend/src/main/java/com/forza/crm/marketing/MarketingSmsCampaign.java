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
@Table(name = "marketing_sms_campaigns")
public class MarketingSmsCampaign {
    @Id private UUID id;
    @Column(name = "organization_id", nullable = false) private UUID organizationId;
    @Column(name = "campaign_id") private UUID campaignId;
    @Column(name = "segment_id") private UUID segmentId;
    @Column(nullable = false, length = 180) private String name;
    @Column(name = "message_body", nullable = false, length = 640) private String messageBody;
    @Column(name = "sender_id", length = 60) private String senderId;
    @Column(nullable = false, length = 40) private String status;
    @Column(name = "scheduled_at") private Instant scheduledAt;
    @Column(name = "sent_at") private Instant sentAt;
    @Column(name = "recipient_count", nullable = false) private int recipientCount;
    @Column(name = "sent_count", nullable = false) private int sentCount;
    @Column(name = "failed_count", nullable = false) private int failedCount;
    @Column(name = "opted_out_count", nullable = false) private int optedOutCount;
    @Column(name = "last_error", length = 500) private String lastError;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected MarketingSmsCampaign() {}

    public MarketingSmsCampaign(UUID id, UUID organizationId, UUID campaignId, UUID segmentId, String name,
                                String messageBody, String senderId, String status, Instant scheduledAt) {
        this.id = id;
        this.organizationId = organizationId;
        this.campaignId = campaignId;
        this.segmentId = segmentId;
        this.name = name;
        this.messageBody = messageBody;
        this.senderId = senderId;
        this.status = status;
        this.scheduledAt = scheduledAt;
    }

    @PrePersist void onCreate() { Instant now = Instant.now(); createdAt = now; updatedAt = now; }
    @PreUpdate void onUpdate() { updatedAt = Instant.now(); }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public UUID getCampaignId() { return campaignId; }
    public UUID getSegmentId() { return segmentId; }
    public String getName() { return name; }
    public String getMessageBody() { return messageBody; }
    public String getSenderId() { return senderId; }
    public String getStatus() { return status; }
    public Instant getScheduledAt() { return scheduledAt; }
    public Instant getSentAt() { return sentAt; }
    public int getRecipientCount() { return recipientCount; }
    public int getSentCount() { return sentCount; }
    public int getFailedCount() { return failedCount; }
    public int getOptedOutCount() { return optedOutCount; }
    public String getLastError() { return lastError; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void recordSendResult(String status, int recipientCount, int sentCount, int failedCount, int optedOutCount, String lastError) {
        this.status = status;
        this.recipientCount = recipientCount;
        this.sentCount = sentCount;
        this.failedCount = failedCount;
        this.optedOutCount = optedOutCount;
        this.lastError = lastError;
        if ("SENT".equals(status)) {
            this.sentAt = Instant.now();
        }
    }
}
