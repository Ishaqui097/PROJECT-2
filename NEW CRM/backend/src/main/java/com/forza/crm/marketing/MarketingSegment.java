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
@Table(name = "marketing_segments")
public class MarketingSegment {
    @Id private UUID id;
    @Column(name = "organization_id", nullable = false) private UUID organizationId;
    @Column(nullable = false, length = 180) private String name;
    @Column(length = 1000) private String description;
    @Column(name = "target_entity", nullable = false, length = 30) private String targetEntity;
    @Column(name = "criteria_json", nullable = false, length = 4000) private String criteriaJson;
    @Column(name = "is_dynamic", nullable = false) private boolean isDynamic;
    @Column(name = "last_evaluated_count", nullable = false) private int lastEvaluatedCount;
    @Column(name = "last_evaluated_at") private Instant lastEvaluatedAt;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected MarketingSegment() {}

    public MarketingSegment(UUID id, UUID organizationId, String name, String description, String targetEntity,
                            String criteriaJson, boolean isDynamic, int lastEvaluatedCount, Instant lastEvaluatedAt) {
        this.id = id;
        this.organizationId = organizationId;
        this.name = name;
        this.description = description;
        this.targetEntity = targetEntity;
        this.criteriaJson = criteriaJson;
        this.isDynamic = isDynamic;
        this.lastEvaluatedCount = lastEvaluatedCount;
        this.lastEvaluatedAt = lastEvaluatedAt;
    }

    @PrePersist void onCreate() { Instant now = Instant.now(); createdAt = now; updatedAt = now; }
    @PreUpdate void onUpdate() { updatedAt = Instant.now(); }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getTargetEntity() { return targetEntity; }
    public String getCriteriaJson() { return criteriaJson; }
    public boolean isDynamic() { return isDynamic; }
    public int getLastEvaluatedCount() { return lastEvaluatedCount; }
    public Instant getLastEvaluatedAt() { return lastEvaluatedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void update(String name, String description, String targetEntity, String criteriaJson, boolean isDynamic) {
        this.name = name;
        this.description = description;
        this.targetEntity = targetEntity;
        this.criteriaJson = criteriaJson;
        this.isDynamic = isDynamic;
    }

    public void recordEvaluation(int count) {
        this.lastEvaluatedCount = count;
        this.lastEvaluatedAt = Instant.now();
    }
}
