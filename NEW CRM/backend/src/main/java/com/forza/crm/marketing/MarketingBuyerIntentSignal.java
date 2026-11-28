package com.forza.crm.marketing;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "marketing_buyer_intent_signals")
public class MarketingBuyerIntentSignal {
    @Id private UUID id;
    @Column(name = "organization_id", nullable = false) private UUID organizationId;
    @Column(name = "company_id") private UUID companyId;
    @Column(name = "contact_id") private UUID contactId;
    @Column(name = "lead_id") private UUID leadId;
    @Column(name = "campaign_id") private UUID campaignId;
    @Column(name = "signal_type", nullable = false, length = 50) private String signalType;
    @Column(name = "signal_source", nullable = false, length = 120) private String signalSource;
    @Column(nullable = false, length = 30) private String category;
    @Column(name = "strength_score", nullable = false) private int strengthScore;
    @Column(nullable = false, length = 500) private String summary;
    @Column(name = "occurred_at", nullable = false) private Instant occurredAt;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;

    protected MarketingBuyerIntentSignal() {}

    public MarketingBuyerIntentSignal(UUID id, UUID organizationId, UUID companyId, UUID contactId, UUID leadId,
                                      UUID campaignId, String signalType, String signalSource, String category,
                                      int strengthScore, String summary, Instant occurredAt) {
        this.id = id;
        this.organizationId = organizationId;
        this.companyId = companyId;
        this.contactId = contactId;
        this.leadId = leadId;
        this.campaignId = campaignId;
        this.signalType = signalType;
        this.signalSource = signalSource;
        this.category = category;
        this.strengthScore = strengthScore;
        this.summary = summary;
        this.occurredAt = occurredAt != null ? occurredAt : Instant.now();
    }

    @PrePersist void onCreate() { createdAt = Instant.now(); }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public UUID getCompanyId() { return companyId; }
    public UUID getContactId() { return contactId; }
    public UUID getLeadId() { return leadId; }
    public UUID getCampaignId() { return campaignId; }
    public String getSignalType() { return signalType; }
    public String getSignalSource() { return signalSource; }
    public String getCategory() { return category; }
    public int getStrengthScore() { return strengthScore; }
    public String getSummary() { return summary; }
    public Instant getOccurredAt() { return occurredAt; }
    public Instant getCreatedAt() { return createdAt; }
}
