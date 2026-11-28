package com.forza.crm.settings;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class CrmSettingsDtos {
    private CrmSettingsDtos() {}

    public record ConfigOptionDto(
        UUID id,
        String category,
        String optionKey,
        String label,
        int sortOrder,
        Integer probability,
        boolean active,
        boolean system
    ) {
        public static ConfigOptionDto from(CrmConfigOption opt) {
            return new ConfigOptionDto(
                opt.getId(), opt.getCategory(), opt.getOptionKey(), opt.getLabel(),
                opt.getSortOrder(), opt.getProbability(), opt.isActive(), opt.isSystem()
            );
        }
    }

    public record CustomFieldDto(
        UUID id,
        String entityType,
        String fieldKey,
        String label,
        String fieldType,
        String optionsJson,
        boolean required,
        boolean active
    ) {
        public static CustomFieldDto from(CrmCustomField f) {
            return new CustomFieldDto(
                f.getId(), f.getEntityType(), f.getFieldKey(), f.getLabel(),
                f.getFieldType(), f.getOptionsJson(), f.isRequired(), f.isActive()
            );
        }
    }

    public record WorkspaceSettingsDto(
        String defaultCurrency,
        String defaultPipelineName,
        String dashboardWidgets
    ) {
        public static WorkspaceSettingsDto from(CrmWorkspaceSettings s) {
            return new WorkspaceSettingsDto(s.getDefaultCurrency(), s.getDefaultPipelineName(), s.getDashboardWidgets());
        }
    }

    public record CrmSettingsBundle(
        Map<String, List<ConfigOptionDto>> optionsByCategory,
        List<CustomFieldDto> customFields,
        WorkspaceSettingsDto workspaceSettings
    ) {}

    public record CreateOptionRequest(
        @NotBlank @Size(max = 60) String category,
        @NotBlank @Size(max = 60) String optionKey,
        @NotBlank @Size(max = 120) String label,
        Integer sortOrder,
        @Min(0) @Max(100) Integer probability
    ) {}

    public record UpdateOptionRequest(
        @NotBlank @Size(max = 120) String label,
        Integer sortOrder,
        @Min(0) @Max(100) Integer probability,
        Boolean active
    ) {}

    public record CreateCustomFieldRequest(
        @NotBlank @Size(max = 40) String entityType,
        @NotBlank @Size(max = 60) String fieldKey,
        @NotBlank @Size(max = 120) String label,
        @NotBlank @Size(max = 30) String fieldType,
        @Size(max = 2000) String optionsJson,
        boolean required
    ) {}

    public record UpdateWorkspaceSettingsRequest(
        @NotBlank @Size(max = 10) String defaultCurrency,
        @NotBlank @Size(max = 80) String defaultPipelineName,
        @NotBlank @Size(max = 500) String dashboardWidgets
    ) {}
}
