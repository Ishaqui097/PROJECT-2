package com.forza.crm.marketing;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "marketing_ad_campaigns")
public class MarketingAdCampaign {
    @Id private UUID id;
    @Column(name = "organization_id", nullable = false) private UUID organizationId;
    @Column(name = "campaign_id") private UUID campaignId;
    @Column(nullable = false, length = 40) private String platform;
    @Column(name = "external_account_id", length = 120) private String externalAccountId;
    @Column(nullable = false, length = 180) private String name;
    @Column(nullable = false, length = 30) private String status;
    @Column(name = "data_source", nullable = false, length = 30) private String dataSource;
    @Column(nullable = false, precision = 14, scale = 2) private BigDecimal budget;
    @Column(nullable = false, precision = 14, scale = 2) private BigDecimal spend;
    @Column(nullable = false) private long impressions;
    @Column(nullable = false) private long clicks;
    @Column(nullable = false) private int conversions;
    @Column(name = "utm_campaign", length = 140) private String utmCampaign;
    @Column(name = "start_date") private LocalDate startDate;
    @Column(name = "end_date") private LocalDate endDate;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected MarketingAdCampaign() {}

    public MarketingAdCampaign(UUID id, UUID organizationId, UUID campaignId, String platform, String externalAccountId,
                               String name, String status, String dataSource, BigDecimal budget, BigDecimal spend,
                               long impressions, long clicks, int conversions, String utmCampaign,
                               LocalDate startDate, LocalDate endDate) {
        this.id = id;
        this.organizationId = organizationId;
        this.campaignId = campaignId;
        this.platform = platform;
        this.externalAccountId = externalAccountId;
        this.name = name;
        this.status = status;
        this.dataSource = dataSource;
        this.budget = budget;
        this.spend = spend;
        this.impressions = impressions;
        this.clicks = clicks;
        this.conversions = conversions;
        this.utmCampaign = utmCampaign;
        this.startDate = startDate;
        this.endDate = endDate;
    }

    @PrePersist void onCreate() { Instant now = Instant.now(); createdAt = now; updatedAt = now; }
    @PreUpdate void onUpdate() { updatedAt = Instant.now(); }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public UUID getCampaignId() { return campaignId; }
    public String getPlatform() { return platform; }
    public String getExternalAccountId() { return externalAccountId; }
    public String getName() { return name; }
    public String getStatus() { return status; }
    public String getDataSource() { return dataSource; }
    public BigDecimal getBudget() { return budget; }
    public BigDecimal getSpend() { return spend; }
    public long getImpressions() { return impressions; }
    public long getClicks() { return clicks; }
    public int getConversions() { return conversions; }
    public String getUtmCampaign() { return utmCampaign; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
