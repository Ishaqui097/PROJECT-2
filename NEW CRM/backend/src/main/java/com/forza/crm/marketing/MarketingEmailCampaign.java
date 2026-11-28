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
@Table(name = "marketing_email_campaigns")
public class MarketingEmailCampaign {
    @Id private UUID id;
    @Column(name = "organization_id", nullable = false) private UUID organizationId;
    @Column(name = "campaign_id") private UUID campaignId;
    @Column(name = "segment_id") private UUID segmentId;
    @Column(name = "template_id") private UUID templateId;
    @Column(nullable = false, length = 180) private String name;
    @Column(name = "subject_line", nullable = false, length = 240) private String subjectLine;
    @Column(name = "from_name", nullable = false, length = 120) private String fromName;
    @Column(name = "from_email", nullable = false, length = 320) private String fromEmail;
    @Column(name = "reply_to", length = 320) private String replyTo;
    @Column(name = "body_html", nullable = false, columnDefinition = "TEXT") private String bodyHtml;
    @Column(nullable = false, length = 40) private String status;
    @Column(name = "scheduled_at") private Instant scheduledAt;
    @Column(name = "sent_at") private Instant sentAt;
    @Column(name = "recipient_count", nullable = false) private int recipientCount;
    @Column(name = "sent_count", nullable = false) private int sentCount;
    @Column(name = "failed_count", nullable = false) private int failedCount;
    @Column(name = "suppressed_count", nullable = false) private int suppressedCount;
    @Column(name = "open_count", nullable = false) private int openCount;
    @Column(name = "click_count", nullable = false) private int clickCount;
    @Column(name = "bounce_count", nullable = false) private int bounceCount;
    @Column(name = "unsubscribe_count", nullable = false) private int unsubscribeCount;
    @Column(name = "last_error", length = 500) private String lastError;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected MarketingEmailCampaign() {}

    public MarketingEmailCampaign(UUID id, UUID organizationId, UUID campaignId, UUID segmentId, UUID templateId,
                                  String name, String subjectLine, String fromName, String fromEmail, String replyTo,
                                  String bodyHtml, String status, Instant scheduledAt) {
        this.id = id;
        this.organizationId = organizationId;
        this.campaignId = campaignId;
        this.segmentId = segmentId;
        this.templateId = templateId;
        this.name = name;
        this.subjectLine = subjectLine;
        this.fromName = fromName;
        this.fromEmail = fromEmail;
        this.replyTo = replyTo;
        this.bodyHtml = bodyHtml;
        this.status = status;
        this.scheduledAt = scheduledAt;
    }

    @PrePersist void onCreate() { Instant now = Instant.now(); createdAt = now; updatedAt = now; }
    @PreUpdate void onUpdate() { updatedAt = Instant.now(); }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public UUID getCampaignId() { return campaignId; }
    public UUID getSegmentId() { return segmentId; }
    public UUID getTemplateId() { return templateId; }
    public String getName() { return name; }
    public String getSubjectLine() { return subjectLine; }
    public String getFromName() { return fromName; }
    public String getFromEmail() { return fromEmail; }
    public String getReplyTo() { return replyTo; }
    public String getBodyHtml() { return bodyHtml; }
    public String getStatus() { return status; }
    public Instant getScheduledAt() { return scheduledAt; }
    public Instant getSentAt() { return sentAt; }
    public int getRecipientCount() { return recipientCount; }
    public int getSentCount() { return sentCount; }
    public int getFailedCount() { return failedCount; }
    public int getSuppressedCount() { return suppressedCount; }
    public int getOpenCount() { return openCount; }
    public int getClickCount() { return clickCount; }
    public int getBounceCount() { return bounceCount; }
    public int getUnsubscribeCount() { return unsubscribeCount; }
    public String getLastError() { return lastError; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void recordSendResult(String status, int recipientCount, int sentCount, int failedCount, int suppressedCount, String lastError) {
        this.status = status;
        this.recipientCount = recipientCount;
        this.sentCount = sentCount;
        this.failedCount = failedCount;
        this.suppressedCount = suppressedCount;
        this.lastError = lastError;
        if ("SENT".equals(status)) {
            this.sentAt = Instant.now();
        }
    }
}
