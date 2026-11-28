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
@Table(name = "marketing_ctas")
public class MarketingCta {
    @Id private UUID id;
    @Column(name = "organization_id", nullable = false) private UUID organizationId;
    @Column(name = "campaign_id") private UUID campaignId;
    @Column(nullable = false, length = 180) private String name;
    @Column(name = "cta_type", nullable = false, length = 30) private String ctaType;
    @Column(length = 240) private String headline;
    @Column(name = "button_text", nullable = false, length = 80) private String buttonText;
    @Column(name = "destination_url", length = 500) private String destinationUrl;
    @Column(name = "embed_slug", nullable = false, length = 120) private String embedSlug;
    @Column(name = "capture_fields_json", nullable = false, length = 2000) private String captureFieldsJson;
    @Column(nullable = false, length = 30) private String status;
    @Column(name = "views_count", nullable = false) private long viewsCount;
    @Column(name = "clicks_count", nullable = false) private long clicksCount;
    @Column(name = "submissions_count", nullable = false) private long submissionsCount;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected MarketingCta() {}

    public MarketingCta(UUID id, UUID organizationId, UUID campaignId, String name, String ctaType, String headline,
                        String buttonText, String destinationUrl, String embedSlug, String captureFieldsJson, String status) {
        this.id = id;
        this.organizationId = organizationId;
        this.campaignId = campaignId;
        this.name = name;
        this.ctaType = ctaType;
        this.headline = headline;
        this.buttonText = buttonText;
        this.destinationUrl = destinationUrl;
        this.embedSlug = embedSlug;
        this.captureFieldsJson = captureFieldsJson;
        this.status = status;
    }

    @PrePersist void onCreate() { Instant now = Instant.now(); createdAt = now; updatedAt = now; }
    @PreUpdate void onUpdate() { updatedAt = Instant.now(); }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public UUID getCampaignId() { return campaignId; }
    public String getName() { return name; }
    public String getCtaType() { return ctaType; }
    public String getHeadline() { return headline; }
    public String getButtonText() { return buttonText; }
    public String getDestinationUrl() { return destinationUrl; }
    public String getEmbedSlug() { return embedSlug; }
    public String getCaptureFieldsJson() { return captureFieldsJson; }
    public String getStatus() { return status; }
    public long getViewsCount() { return viewsCount; }
    public long getClicksCount() { return clicksCount; }
    public long getSubmissionsCount() { return submissionsCount; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void incrementView() { this.viewsCount++; }
    public void incrementClick() { this.clicksCount++; }
    public void incrementSubmission() { this.submissionsCount++; }
}
