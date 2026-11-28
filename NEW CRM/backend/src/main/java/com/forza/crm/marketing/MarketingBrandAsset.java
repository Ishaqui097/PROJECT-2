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
@Table(name = "marketing_brand_assets")
public class MarketingBrandAsset {
    @Id private UUID id;
    @Column(name = "organization_id", nullable = false) private UUID organizationId;
    @Column(name = "brand_profile_id") private UUID brandProfileId;
    @Column(nullable = false, length = 180) private String name;
    @Column(name = "asset_type", nullable = false, length = 40) private String assetType;
    @Column(length = 500) private String url;
    @Column(name = "content_text", length = 4000) private String contentText;
    @Column(length = 300) private String tags;
    @Column(nullable = false) private boolean approved;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected MarketingBrandAsset() {}

    public MarketingBrandAsset(UUID id, UUID organizationId, UUID brandProfileId, String name, String assetType,
                               String url, String contentText, String tags, boolean approved) {
        this.id = id;
        this.organizationId = organizationId;
        this.brandProfileId = brandProfileId;
        this.name = name;
        this.assetType = assetType;
        this.url = url;
        this.contentText = contentText;
        this.tags = tags;
        this.approved = approved;
    }

    @PrePersist void onCreate() { Instant now = Instant.now(); createdAt = now; updatedAt = now; }
    @PreUpdate void onUpdate() { updatedAt = Instant.now(); }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public UUID getBrandProfileId() { return brandProfileId; }
    public String getName() { return name; }
    public String getAssetType() { return assetType; }
    public String getUrl() { return url; }
    public String getContentText() { return contentText; }
    public String getTags() { return tags; }
    public boolean isApproved() { return approved; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
