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
@Table(name = "marketing_campaigns")
public class MarketingCampaign {
    @Id private UUID id;
    @Column(name = "organization_id", nullable = false) private UUID organizationId;
    @Column(nullable = false, length = 180) private String name;
    @Column(nullable = false, length = 40) private String channel;
    @Column(nullable = false, length = 40) private String objective;
    @Column(nullable = false, length = 30) private String status;
    @Column(nullable = false, precision = 14, scale = 2) private BigDecimal budget;
    @Column(name = "actual_spend", nullable = false, precision = 14, scale = 2) private BigDecimal actualSpend;
    @Column(name = "start_date") private LocalDate startDate;
    @Column(name = "end_date") private LocalDate endDate;
    @Column(name = "owner_subject", length = 255) private String ownerSubject;
    @Column(name = "target_segment_id") private UUID targetSegmentId;
    @Column(name = "utm_campaign", length = 140) private String utmCampaign;
    @Column(length = 4000) private String description;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected MarketingCampaign() {}

    public MarketingCampaign(UUID id, UUID organizationId, String name, String channel, String objective, String status,
                             BigDecimal budget, BigDecimal actualSpend, LocalDate startDate, LocalDate endDate,
                             String ownerSubject, UUID targetSegmentId, String utmCampaign, String description) {
        this.id = id;
        this.organizationId = organizationId;
        this.name = name;
        this.channel = channel;
        this.objective = objective;
        this.status = status;
        this.budget = budget;
        this.actualSpend = actualSpend;
        this.startDate = startDate;
        this.endDate = endDate;
        this.ownerSubject = ownerSubject;
        this.targetSegmentId = targetSegmentId;
        this.utmCampaign = utmCampaign;
        this.description = description;
    }

    @PrePersist void onCreate() { Instant now = Instant.now(); createdAt = now; updatedAt = now; }
    @PreUpdate void onUpdate() { updatedAt = Instant.now(); }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public String getName() { return name; }
    public String getChannel() { return channel; }
    public String getObjective() { return objective; }
    public String getStatus() { return status; }
    public BigDecimal getBudget() { return budget; }
    public BigDecimal getActualSpend() { return actualSpend; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public String getOwnerSubject() { return ownerSubject; }
    public UUID getTargetSegmentId() { return targetSegmentId; }
    public String getUtmCampaign() { return utmCampaign; }
    public String getDescription() { return description; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void update(String name, String channel, String objective, String status, BigDecimal budget,
                       BigDecimal actualSpend, LocalDate startDate, LocalDate endDate, String ownerSubject,
                       UUID targetSegmentId, String utmCampaign, String description) {
        this.name = name;
        this.channel = channel;
        this.objective = objective;
        this.status = status;
        this.budget = budget;
        this.actualSpend = actualSpend;
        this.startDate = startDate;
        this.endDate = endDate;
        this.ownerSubject = ownerSubject;
        this.targetSegmentId = targetSegmentId;
        this.utmCampaign = utmCampaign;
        this.description = description;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
