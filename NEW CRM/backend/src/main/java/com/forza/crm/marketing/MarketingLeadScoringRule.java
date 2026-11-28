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
@Table(name = "marketing_lead_scoring_rules")
public class MarketingLeadScoringRule {
    @Id private UUID id;
    @Column(name = "organization_id", nullable = false) private UUID organizationId;
    @Column(nullable = false, length = 180) private String name;
    @Column(nullable = false, length = 30) private String category;
    @Column(name = "condition_field", nullable = false, length = 60) private String conditionField;
    @Column(nullable = false, length = 30) private String operator;
    @Column(name = "condition_value", length = 240) private String conditionValue;
    @Column(nullable = false) private int points;
    @Column(nullable = false) private boolean active;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected MarketingLeadScoringRule() {}

    public MarketingLeadScoringRule(UUID id, UUID organizationId, String name, String category, String conditionField,
                                    String operator, String conditionValue, int points, boolean active) {
        this.id = id;
        this.organizationId = organizationId;
        this.name = name;
        this.category = category;
        this.conditionField = conditionField;
        this.operator = operator;
        this.conditionValue = conditionValue;
        this.points = points;
        this.active = active;
    }

    @PrePersist void onCreate() { Instant now = Instant.now(); createdAt = now; updatedAt = now; }
    @PreUpdate void onUpdate() { updatedAt = Instant.now(); }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public String getConditionField() { return conditionField; }
    public String getOperator() { return operator; }
    public String getConditionValue() { return conditionValue; }
    public int getPoints() { return points; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void setActive(boolean active) { this.active = active; }
}
