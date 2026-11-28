package com.forza.crm.settings;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "crm_config_options")
public class CrmConfigOption {
    @Id private UUID id;
    @Column(name = "organization_id", nullable = false) private UUID organizationId;
    @Column(nullable = false, length = 60) private String category;
    @Column(name = "option_key", nullable = false, length = 60) private String optionKey;
    @Column(nullable = false, length = 120) private String label;
    @Column(name = "sort_order", nullable = false) private int sortOrder;
    private Integer probability;
    @Column(name = "is_active", nullable = false) private boolean active;
    @Column(name = "is_system", nullable = false) private boolean system;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected CrmConfigOption() {}

    public CrmConfigOption(UUID id, UUID organizationId, String category, String optionKey, String label,
                           int sortOrder, Integer probability, boolean active, boolean system) {
        this.id = id;
        this.organizationId = organizationId;
        this.category = category;
        this.optionKey = optionKey;
        this.label = label;
        this.sortOrder = sortOrder;
        this.probability = probability;
        this.active = active;
        this.system = system;
    }

    @PrePersist void onCreate() { Instant now = Instant.now(); createdAt = now; updatedAt = now; }
    @PreUpdate void onUpdate() { updatedAt = Instant.now(); }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public String getCategory() { return category; }
    public String getOptionKey() { return optionKey; }
    public String getLabel() { return label; }
    public int getSortOrder() { return sortOrder; }
    public Integer getProbability() { return probability; }
    public boolean isActive() { return active; }
    public boolean isSystem() { return system; }

    public void update(String label, int sortOrder, Integer probability, boolean active) {
        this.label = label;
        this.sortOrder = sortOrder;
        this.probability = probability;
        this.active = active;
    }
}
