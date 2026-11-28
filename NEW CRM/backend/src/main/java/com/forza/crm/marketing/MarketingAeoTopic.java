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
@Table(name = "marketing_aeo_topics")
public class MarketingAeoTopic {
    @Id private UUID id;
    @Column(name = "organization_id", nullable = false) private UUID organizationId;
    @Column(name = "campaign_id") private UUID campaignId;
    @Column(name = "topic_prompt", nullable = false, length = 500) private String topicPrompt;
    @Column(name = "target_brand", nullable = false, length = 180) private String targetBrand;
    @Column(length = 500) private String competitors;
    @Column(name = "target_url", length = 500) private String targetUrl;
    @Column(name = "visibility_status", nullable = false, length = 40) private String visibilityStatus;
    @Column(name = "citation_score") private Integer citationScore;
    @Column(name = "ai_recommendations", length = 4000) private String aiRecommendations;
    @Column(name = "last_analyzed_at") private Instant lastAnalyzedAt;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected MarketingAeoTopic() {}

    public MarketingAeoTopic(UUID id, UUID organizationId, UUID campaignId, String topicPrompt, String targetBrand,
                             String competitors, String targetUrl, String visibilityStatus, Integer citationScore,
                             String aiRecommendations, Instant lastAnalyzedAt) {
        this.id = id;
        this.organizationId = organizationId;
        this.campaignId = campaignId;
        this.topicPrompt = topicPrompt;
        this.targetBrand = targetBrand;
        this.competitors = competitors;
        this.targetUrl = targetUrl;
        this.visibilityStatus = visibilityStatus;
        this.citationScore = citationScore;
        this.aiRecommendations = aiRecommendations;
        this.lastAnalyzedAt = lastAnalyzedAt;
    }

    @PrePersist void onCreate() { Instant now = Instant.now(); createdAt = now; updatedAt = now; }
    @PreUpdate void onUpdate() { updatedAt = Instant.now(); }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public UUID getCampaignId() { return campaignId; }
    public String getTopicPrompt() { return topicPrompt; }
    public String getTargetBrand() { return targetBrand; }
    public String getCompetitors() { return competitors; }
    public String getTargetUrl() { return targetUrl; }
    public String getVisibilityStatus() { return visibilityStatus; }
    public Integer getCitationScore() { return citationScore; }
    public String getAiRecommendations() { return aiRecommendations; }
    public Instant getLastAnalyzedAt() { return lastAnalyzedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void recordAnalysis(String visibilityStatus, Integer citationScore, String aiRecommendations) {
        this.visibilityStatus = visibilityStatus;
        this.citationScore = citationScore;
        this.aiRecommendations = aiRecommendations;
        this.lastAnalyzedAt = Instant.now();
    }
}
