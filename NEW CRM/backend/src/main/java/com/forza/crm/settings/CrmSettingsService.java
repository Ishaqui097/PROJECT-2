package com.forza.crm.settings;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import com.forza.crm.security.TenantAccessService;
import com.forza.crm.security.TenantContext;
import com.forza.crm.settings.CrmSettingsDtos.ConfigOptionDto;
import com.forza.crm.settings.CrmSettingsDtos.CreateCustomFieldRequest;
import com.forza.crm.settings.CrmSettingsDtos.CreateOptionRequest;
import com.forza.crm.settings.CrmSettingsDtos.CrmSettingsBundle;
import com.forza.crm.settings.CrmSettingsDtos.CustomFieldDto;
import com.forza.crm.settings.CrmSettingsDtos.UpdateOptionRequest;
import com.forza.crm.settings.CrmSettingsDtos.UpdateWorkspaceSettingsRequest;
import com.forza.crm.settings.CrmSettingsDtos.WorkspaceSettingsDto;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CrmSettingsService {
    private final CrmConfigOptionRepository options;
    private final CrmCustomFieldRepository customFields;
    private final CrmWorkspaceSettingsRepository workspaceSettings;
    private final TenantAccessService tenantAccess;

    public CrmSettingsService(
        CrmConfigOptionRepository options,
        CrmCustomFieldRepository customFields,
        CrmWorkspaceSettingsRepository workspaceSettings,
        TenantAccessService tenantAccess
    ) {
        this.options = options;
        this.customFields = customFields;
        this.workspaceSettings = workspaceSettings;
        this.tenantAccess = tenantAccess;
    }

    @Transactional
    public CrmSettingsBundle getAllSettings(TenantContext tenant) {
        UUID orgId = tenant.organizationId();
        if (options.countByOrganizationId(orgId) == 0) {
            seedDefaults(orgId);
        }
        CrmWorkspaceSettings ws = workspaceSettings.findByOrganizationId(orgId)
            .orElseGet(() -> workspaceSettings.save(new CrmWorkspaceSettings(orgId)));

        Map<String, List<ConfigOptionDto>> grouped = new LinkedHashMap<>();
        for (CrmConfigOption opt : options.findByOrganizationIdOrderByCategoryAscSortOrderAsc(orgId)) {
            grouped.computeIfAbsent(opt.getCategory(), k -> new ArrayList<>()).add(ConfigOptionDto.from(opt));
        }
        List<CustomFieldDto> fields = customFields.findByOrganizationIdOrderByEntityTypeAscLabelAsc(orgId)
            .stream().map(CustomFieldDto::from).toList();

        return new CrmSettingsBundle(grouped, fields, WorkspaceSettingsDto.from(ws));
    }

    @Transactional
    public ConfigOptionDto createOption(TenantContext tenant, CreateOptionRequest request) {
        tenantAccess.requireManager(tenant);
        UUID orgId = tenant.organizationId();
        String category = request.category().trim().toUpperCase(Locale.ROOT);
        String key = request.optionKey().trim().toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9_]+", "_");
        if (options.existsByOrganizationIdAndCategoryAndOptionKeyIgnoreCase(orgId, category, key)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Option key already exists in this category.");
        }
        CrmConfigOption saved = options.save(new CrmConfigOption(
            UUID.randomUUID(),
            orgId,
            category,
            key,
            request.label().trim(),
            request.sortOrder() != null ? request.sortOrder() : 100,
            request.probability(),
            true,
            false
        ));
        return ConfigOptionDto.from(saved);
    }

    @Transactional
    public ConfigOptionDto updateOption(TenantContext tenant, UUID id, UpdateOptionRequest request) {
        tenantAccess.requireManager(tenant);
        CrmConfigOption option = options.findByIdAndOrganizationId(id, tenant.organizationId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Configuration option not found."));
        option.update(
            request.label().trim(),
            request.sortOrder() != null ? request.sortOrder() : option.getSortOrder(),
            request.probability() != null ? request.probability() : option.getProbability(),
            request.active() != null ? request.active() : option.isActive()
        );
        return ConfigOptionDto.from(options.save(option));
    }

    @Transactional
    public void deleteOption(TenantContext tenant, UUID id) {
        tenantAccess.requireManager(tenant);
        CrmConfigOption option = options.findByIdAndOrganizationId(id, tenant.organizationId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Configuration option not found."));
        if (option.isSystem()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "System options cannot be deleted; deactivate instead.");
        }
        options.delete(option);
    }

    @Transactional
    public CustomFieldDto createCustomField(TenantContext tenant, CreateCustomFieldRequest request) {
        tenantAccess.requireManager(tenant);
        UUID orgId = tenant.organizationId();
        String entityType = request.entityType().trim().toUpperCase(Locale.ROOT);
        String key = request.fieldKey().trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]+", "_");
        if (customFields.existsByOrganizationIdAndEntityTypeAndFieldKeyIgnoreCase(orgId, entityType, key)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A custom field with this key already exists.");
        }
        CrmCustomField saved = customFields.save(new CrmCustomField(
            UUID.randomUUID(),
            orgId,
            entityType,
            key,
            request.label().trim(),
            request.fieldType().trim().toUpperCase(Locale.ROOT),
            request.optionsJson(),
            request.required()
        ));
        return CustomFieldDto.from(saved);
    }

    @Transactional
    public void deleteCustomField(TenantContext tenant, UUID id) {
        tenantAccess.requireManager(tenant);
        CrmCustomField field = customFields.findByIdAndOrganizationId(id, tenant.organizationId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Custom field not found."));
        customFields.delete(field);
    }

    @Transactional
    public WorkspaceSettingsDto updateWorkspaceSettings(TenantContext tenant, UpdateWorkspaceSettingsRequest request) {
        tenantAccess.requireManager(tenant);
        UUID orgId = tenant.organizationId();
        CrmWorkspaceSettings ws = workspaceSettings.findByOrganizationId(orgId)
            .orElseGet(() -> new CrmWorkspaceSettings(orgId));
        ws.update(
            request.defaultCurrency().trim().toUpperCase(Locale.ROOT),
            request.defaultPipelineName().trim(),
            request.dashboardWidgets().trim()
        );
        return WorkspaceSettingsDto.from(workspaceSettings.save(ws));
    }

    private void seedDefaults(UUID orgId) {
        List<CrmConfigOption> defaults = List.of(
            opt(orgId, "LEAD_STATUS", "NEW", "New", 1, null, true),
            opt(orgId, "LEAD_STATUS", "CONTACTED", "Contacted", 2, null, true),
            opt(orgId, "LEAD_STATUS", "QUALIFIED", "Qualified", 3, null, true),
            opt(orgId, "LEAD_STATUS", "UNQUALIFIED", "Unqualified", 4, null, true),
            opt(orgId, "LEAD_STATUS", "CONVERTED", "Converted", 5, null, true),

            opt(orgId, "LEAD_PRIORITY", "LOW", "Low", 1, null, true),
            opt(orgId, "LEAD_PRIORITY", "MEDIUM", "Medium", 2, null, true),
            opt(orgId, "LEAD_PRIORITY", "HIGH", "High", 3, null, true),
            opt(orgId, "LEAD_PRIORITY", "URGENT", "Urgent", 4, null, true),

            opt(orgId, "LEAD_SOURCE", "WEBSITE", "Website", 1, null, false),
            opt(orgId, "LEAD_SOURCE", "REFERRAL", "Referral", 2, null, false),
            opt(orgId, "LEAD_SOURCE", "OUTBOUND", "Outbound", 3, null, false),
            opt(orgId, "LEAD_SOURCE", "EVENT", "Event", 4, null, false),
            opt(orgId, "LEAD_SOURCE", "PARTNER", "Partner", 5, null, false),

            opt(orgId, "DEAL_STAGE", "QUALIFICATION", "Qualification", 1, 20, true),
            opt(orgId, "DEAL_STAGE", "DISCOVERY", "Discovery", 2, 40, true),
            opt(orgId, "DEAL_STAGE", "PROPOSAL", "Proposal", 3, 60, true),
            opt(orgId, "DEAL_STAGE", "NEGOTIATION", "Negotiation", 4, 80, true),
            opt(orgId, "DEAL_STAGE", "CLOSED_WON", "Closed Won", 5, 100, true),
            opt(orgId, "DEAL_STAGE", "CLOSED_LOST", "Closed Lost", 6, 0, true),

            opt(orgId, "ACTIVITY_TYPE", "TASK", "Task", 1, null, true),
            opt(orgId, "ACTIVITY_TYPE", "CALL", "Call", 2, null, true),
            opt(orgId, "ACTIVITY_TYPE", "MEETING", "Meeting", 3, null, true),
            opt(orgId, "ACTIVITY_TYPE", "FOLLOW_UP", "Follow-up", 4, null, true),

            opt(orgId, "ACTIVITY_STATUS", "OPEN", "Open", 1, null, true),
            opt(orgId, "ACTIVITY_STATUS", "IN_PROGRESS", "In Progress", 2, null, true),
            opt(orgId, "ACTIVITY_STATUS", "COMPLETED", "Completed", 3, null, true),
            opt(orgId, "ACTIVITY_STATUS", "CANCELLED", "Cancelled", 4, null, true),

            opt(orgId, "ACTIVITY_PRIORITY", "LOW", "Low", 1, null, true),
            opt(orgId, "ACTIVITY_PRIORITY", "MEDIUM", "Medium", 2, null, true),
            opt(orgId, "ACTIVITY_PRIORITY", "HIGH", "High", 3, null, true),
            opt(orgId, "ACTIVITY_PRIORITY", "URGENT", "Urgent", 4, null, true),

            opt(orgId, "COMPANY_SIZE", "MICRO", "1–9 employees", 1, null, true),
            opt(orgId, "COMPANY_SIZE", "SMALL", "10–49 employees", 2, null, true),
            opt(orgId, "COMPANY_SIZE", "MEDIUM", "50–249 employees", 3, null, true),
            opt(orgId, "COMPANY_SIZE", "LARGE", "250–999 employees", 4, null, true),
            opt(orgId, "COMPANY_SIZE", "ENTERPRISE", "1,000+ employees", 5, null, true)
        );
        defaults.forEach(options::save);
    }

    private static CrmConfigOption opt(UUID orgId, String cat, String key, String label, int order, Integer prob, boolean sys) {
        return new CrmConfigOption(UUID.randomUUID(), orgId, cat, key, label, order, prob, true, sys);
    }
}
