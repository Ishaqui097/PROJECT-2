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
@Table(name = "crm_workspace_settings")
public class CrmWorkspaceSettings {
    @Id
    @Column(name = "organization_id")
    private UUID organizationId;

    @Column(name = "default_currency", nullable = false, length = 10)
    private String defaultCurrency = "USD";

    @Column(name = "default_pipeline_name", nullable = false, length = 80)
    private String defaultPipelineName = "Sales Pipeline";

    @Column(name = "dashboard_widgets", nullable = false, length = 500)
    private String dashboardWidgets = "PIPELINE,WON_REVENUE,RECORDS,ACTIVITIES,RECENT_DEALS,UPCOMING_ACTIVITIES";

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected CrmWorkspaceSettings() {}

    public CrmWorkspaceSettings(UUID organizationId) {
        this.organizationId = organizationId;
    }

    @PrePersist @PreUpdate void touch() { updatedAt = Instant.now(); }

    public UUID getOrganizationId() { return organizationId; }
    public String getDefaultCurrency() { return defaultCurrency; }
    public String getDefaultPipelineName() { return defaultPipelineName; }
    public String getDashboardWidgets() { return dashboardWidgets; }

    public void update(String defaultCurrency, String defaultPipelineName, String dashboardWidgets) {
        this.defaultCurrency = defaultCurrency;
        this.defaultPipelineName = defaultPipelineName;
        this.dashboardWidgets = dashboardWidgets;
    }
}
