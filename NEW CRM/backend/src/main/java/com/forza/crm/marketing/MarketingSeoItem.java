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
@Table(name = "marketing_seo_items")
public class MarketingSeoItem {
    @Id private UUID id;
    @Column(name = "organization_id", nullable = false) private UUID organizationId;
    @Column(name = "campaign_id") private UUID campaignId;
    @Column(name = "item_type", nullable = false, length = 30) private String itemType;
    @Column(name = "keyword_or_url", nullable = false, length = 500) private String keywordOrUrl;
    @Column(name = "page_title", length = 240) private String pageTitle;
    @Column(name = "meta_description", length = 500) private String metaDescription;
    @Column(name = "target_keyword", length = 180) private String targetKeyword;
    @Column(name = "intent_type", nullable = false, length = 40) private String intentType;
    @Column(name = "search_volume_est") private Integer searchVolumeEst;
    @Column(name = "difficulty_est") private Integer difficultyEst;
    @Column(name = "seo_health_score", nullable = false) private int seoHealthScore;
    @Column(length = 4000) private String recommendations;
    @Column(nullable = false, length = 30) private String status;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected MarketingSeoItem() {}

    public MarketingSeoItem(UUID id, UUID organizationId, UUID campaignId, String itemType, String keywordOrUrl,
                            String pageTitle, String metaDescription, String targetKeyword, String intentType,
                            Integer searchVolumeEst, Integer difficultyEst, int seoHealthScore,
                            String recommendations, String status) {
        this.id = id;
        this.organizationId = organizationId;
        this.campaignId = campaignId;
        this.itemType = itemType;
        this.keywordOrUrl = keywordOrUrl;
        this.pageTitle = pageTitle;
        this.metaDescription = metaDescription;
        this.targetKeyword = targetKeyword;
        this.intentType = intentType;
        this.searchVolumeEst = searchVolumeEst;
        this.difficultyEst = difficultyEst;
        this.seoHealthScore = seoHealthScore;
        this.recommendations = recommendations;
        this.status = status;
    }

    @PrePersist void onCreate() { Instant now = Instant.now(); createdAt = now; updatedAt = now; }
    @PreUpdate void onUpdate() { updatedAt = Instant.now(); }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public UUID getCampaignId() { return campaignId; }
    public String getItemType() { return itemType; }
    public String getKeywordOrUrl() { return keywordOrUrl; }
    public String getPageTitle() { return pageTitle; }
    public String getMetaDescription() { return metaDescription; }
    public String getTargetKeyword() { return targetKeyword; }
    public String getIntentType() { return intentType; }
    public Integer getSearchVolumeEst() { return searchVolumeEst; }
    public Integer getDifficultyEst() { return difficultyEst; }
    public int getSeoHealthScore() { return seoHealthScore; }
    public String getRecommendations() { return recommendations; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
