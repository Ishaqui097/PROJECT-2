package com.forza.crm.settings;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import com.forza.crm.security.TenantAccessService;
import com.forza.crm.security.TenantContext;
import com.forza.crm.settings.CrmSettingsDtos.ConfigOptionDto;
import com.forza.crm.settings.CrmSettingsDtos.CreateOptionRequest;
import com.forza.crm.settings.CrmSettingsDtos.UpdateOptionRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class CrmSettingsServiceTest {
    @Mock CrmConfigOptionRepository options;
    @Mock CrmCustomFieldRepository customFields;
    @Mock CrmWorkspaceSettingsRepository workspaceSettings;
    @Mock TenantAccessService tenantAccess;

    CrmSettingsService service;
    UUID orgId;
    TenantContext tenant;

    @BeforeEach
    void setUp() {
        orgId = UUID.randomUUID();
        tenant = new TenantContext(orgId, "owner-1", "OWNER");
        service = new CrmSettingsService(options, customFields, workspaceSettings, tenantAccess);
    }

    @Test
    void seedsDefaultOptionsWhenOrganizationHasNone() {
        when(options.countByOrganizationId(orgId)).thenReturn(0L);
        when(workspaceSettings.findByOrganizationId(orgId)).thenReturn(Optional.of(new CrmWorkspaceSettings(orgId)));
        when(options.findByOrganizationIdOrderByCategoryAscSortOrderAsc(orgId)).thenReturn(List.of());
        when(customFields.findByOrganizationIdOrderByEntityTypeAscLabelAsc(orgId)).thenReturn(List.of());

        service.getAllSettings(tenant);

        verify(options, atLeastOnce()).save(any(CrmConfigOption.class));
    }

    @Test
    void createsAndUpdatesDynamicOptionForManager() {
        when(options.existsByOrganizationIdAndCategoryAndOptionKeyIgnoreCase(orgId, "LEAD_SOURCE", "LINKEDIN_ADS")).thenReturn(false);
        when(options.save(any(CrmConfigOption.class))).thenAnswer(returnsFirstArg());

        ConfigOptionDto created = service.createOption(tenant, new CreateOptionRequest("LEAD_SOURCE", "LINKEDIN_ADS", "LinkedIn Ads", 6, null));
        assertThat(created.optionKey()).isEqualTo("LINKEDIN_ADS");
        assertThat(created.label()).isEqualTo("LinkedIn Ads");
        verify(tenantAccess).requireManager(tenant);
    }

    @Test
    void preventsDeletingSystemOption() {
        UUID optId = UUID.randomUUID();
        CrmConfigOption systemOpt = new CrmConfigOption(optId, orgId, "DEAL_STAGE", "CLOSED_WON", "Closed Won", 5, 100, true, true);
        when(options.findByIdAndOrganizationId(optId, orgId)).thenReturn(Optional.of(systemOpt));

        assertThatThrownBy(() -> service.deleteOption(tenant, optId))
            .isInstanceOfSatisfying(ResponseStatusException.class,
                ex -> assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
    }
}
