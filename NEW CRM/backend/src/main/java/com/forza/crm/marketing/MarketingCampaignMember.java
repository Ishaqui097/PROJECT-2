package com.forza.crm.marketing;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "marketing_campaign_members")
public class MarketingCampaignMember {
    @Id private UUID id;
    @Column(name = "organization_id", nullable = false) private UUID organizationId;
    @Column(name = "campaign_id", nullable = false) private UUID campaignId;
    @Column(name = "lead_id") private UUID leadId;
    @Column(name = "contact_id") private UUID contactId;
    @Column(name = "company_id") private UUID companyId;
    @Column(name = "deal_id") private UUID dealId;
    @Column(name = "touch_type", nullable = false, length = 40) private String touchType;
    @Column(name = "attributed_weight", nullable = false, precision = 5, scale = 2) private BigDecimal attributedWeight;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;

    protected MarketingCampaignMember() {}

    public MarketingCampaignMember(UUID id, UUID organizationId, UUID campaignId, UUID leadId, UUID contactId,
                                   UUID companyId, UUID dealId, String touchType, BigDecimal attributedWeight) {
        this.id = id;
        this.organizationId = organizationId;
        this.campaignId = campaignId;
        this.leadId = leadId;
        this.contactId = contactId;
        this.companyId = companyId;
        this.dealId = dealId;
        this.touchType = touchType;
        this.attributedWeight = attributedWeight;
    }

    @PrePersist void onCreate() { createdAt = Instant.now(); }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public UUID getCampaignId() { return campaignId; }
    public UUID getLeadId() { return leadId; }
    public UUID getContactId() { return contactId; }
    public UUID getCompanyId() { return companyId; }
    public UUID getDealId() { return dealId; }
    public String getTouchType() { return touchType; }
    public BigDecimal getAttributedWeight() { return attributedWeight; }
    public Instant getCreatedAt() { return createdAt; }
}
