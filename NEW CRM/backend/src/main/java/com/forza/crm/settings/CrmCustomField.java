package com.forza.crm.settings;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "crm_custom_fields")
public class CrmCustomField {
    @Id private UUID id;
    @Column(name = "organization_id", nullable = false) private UUID organizationId;
    @Column(name = "entity_type", nullable = false, length = 40) private String entityType;
    @Column(name = "field_key", nullable = false, length = 60) private String fieldKey;
    @Column(nullable = false, length = 120) private String label;
    @Column(name = "field_type", nullable = false, length = 30) private String fieldType;
    @Column(name = "options_json", length = 2000) private String optionsJson;
    @Column(name = "is_required", nullable = false) private boolean required;
    @Column(name = "is_active", nullable = false) private boolean active;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;

    protected CrmCustomField() {}

    public CrmCustomField(UUID id, UUID organizationId, String entityType, String fieldKey, String label,
                          String fieldType, String optionsJson, boolean required) {
        this.id = id;
        this.organizationId = organizationId;
        this.entityType = entityType;
        this.fieldKey = fieldKey;
        this.label = label;
        this.fieldType = fieldType;
        this.optionsJson = optionsJson;
        this.required = required;
        this.active = true;
    }

    @PrePersist void onCreate() { if (createdAt == null) createdAt = Instant.now(); }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public String getEntityType() { return entityType; }
    public String getFieldKey() { return fieldKey; }
    public String getLabel() { return label; }
    public String getFieldType() { return fieldType; }
    public String getOptionsJson() { return optionsJson; }
    public boolean isRequired() { return required; }
    public boolean isActive() { return active; }
}
