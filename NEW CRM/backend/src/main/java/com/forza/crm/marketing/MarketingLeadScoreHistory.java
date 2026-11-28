package com.forza.crm.marketing;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "marketing_lead_score_history")
public class MarketingLeadScoreHistory {
    @Id private UUID id;
    @Column(name = "organization_id", nullable = false) private UUID organizationId;
    @Column(name = "lead_id", nullable = false) private UUID leadId;
    @Column(name = "previous_score", nullable = false) private int previousScore;
    @Column(name = "new_score", nullable = false) private int newScore;
    @Column(nullable = false, length = 2000) private String explanation;
    @Column(name = "triggered_by", nullable = false, length = 120) private String triggeredBy;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;

    protected MarketingLeadScoreHistory() {}

    public MarketingLeadScoreHistory(UUID id, UUID organizationId, UUID leadId, int previousScore, int newScore,
                                     String explanation, String triggeredBy) {
        this.id = id;
        this.organizationId = organizationId;
        this.leadId = leadId;
        this.previousScore = previousScore;
        this.newScore = newScore;
        this.explanation = explanation;
        this.triggeredBy = triggeredBy;
    }

    @PrePersist void onCreate() { createdAt = Instant.now(); }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public UUID getLeadId() { return leadId; }
    public int getPreviousScore() { return previousScore; }
    public int getNewScore() { return newScore; }
    public String getExplanation() { return explanation; }
    public String getTriggeredBy() { return triggeredBy; }
    public Instant getCreatedAt() { return createdAt; }
}
