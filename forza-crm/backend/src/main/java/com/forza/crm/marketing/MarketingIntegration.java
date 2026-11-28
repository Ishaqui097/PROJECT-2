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
@Table(name = "marketing_integrations")
public class MarketingIntegration {
    @Id private UUID id;
    @Column(name = "organization_id", nullable = false) private UUID organizationId;
    @Column(name = "provider_key", nullable = false, length = 60) private String providerKey;
    @Column(nullable = false, length = 30) private String category;
    @Column(name = "display_name", nullable = false, length = 120) private String displayName;
    @Column(nullable = false, length = 30) private String status;
    @Column(name = "config_json", nullable = false, length = 4000) private String configJson;
    @Column(name = "has_credentials", nullable = false) private boolean hasCredentials;
    @Column(name = "status_message", length = 500) private String statusMessage;
    @Column(name = "last_checked_at") private Instant lastCheckedAt;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected MarketingIntegration() {}

    public MarketingIntegration(UUID id, UUID organizationId, String providerKey, String category, String displayName,
                                String status, String configJson, boolean hasCredentials, String statusMessage) {
        this.id = id;
        this.organizationId = organizationId;
        this.providerKey = providerKey;
        this.category = category;
        this.displayName = displayName;
        this.status = status;
        this.configJson = configJson;
        this.hasCredentials = hasCredentials;
        this.statusMessage = statusMessage;
        this.lastCheckedAt = Instant.now();
    }

    @PrePersist void onCreate() { Instant now = Instant.now(); createdAt = now; updatedAt = now; }
    @PreUpdate void onUpdate() { updatedAt = Instant.now(); }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public String getProviderKey() { return providerKey; }
    public String getCategory() { return category; }
    public String getDisplayName() { return displayName; }
    public String getStatus() { return status; }
    public String getConfigJson() { return configJson; }
    public boolean isHasCredentials() { return hasCredentials; }
    public String getStatusMessage() { return statusMessage; }
    public Instant getLastCheckedAt() { return lastCheckedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void updateConfig(String status, String configJson, boolean hasCredentials, String statusMessage) {
        this.status = status;
        this.configJson = configJson;
        this.hasCredentials = hasCredentials;
        this.statusMessage = statusMessage;
        this.lastCheckedAt = Instant.now();
    }
}
