package com.forza.crm.settings;

import java.util.UUID;
import com.forza.crm.security.TenantAccessService;
import com.forza.crm.settings.CrmSettingsDtos.ConfigOptionDto;
import com.forza.crm.settings.CrmSettingsDtos.CreateCustomFieldRequest;
import com.forza.crm.settings.CrmSettingsDtos.CreateOptionRequest;
import com.forza.crm.settings.CrmSettingsDtos.CrmSettingsBundle;
import com.forza.crm.settings.CrmSettingsDtos.CustomFieldDto;
import com.forza.crm.settings.CrmSettingsDtos.UpdateOptionRequest;
import com.forza.crm.settings.CrmSettingsDtos.UpdateWorkspaceSettingsRequest;
import com.forza.crm.settings.CrmSettingsDtos.WorkspaceSettingsDto;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1/settings")
public class CrmSettingsController {
    private final CrmSettingsService settingsService;
    private final TenantAccessService tenantAccess;

    public CrmSettingsController(CrmSettingsService settingsService, TenantAccessService tenantAccess) {
        this.settingsService = settingsService;
        this.tenantAccess = tenantAccess;
    }

    @GetMapping
    public CrmSettingsBundle getAll(@AuthenticationPrincipal Jwt jwt) {
        return settingsService.getAllSettings(tenantAccess.require(jwt));
    }

    @PostMapping("/options")
    public ResponseEntity<ConfigOptionDto> createOption(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateOptionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(settingsService.createOption(tenantAccess.require(jwt), request));
    }

    @PutMapping("/options/{id}")
    public ConfigOptionDto updateOption(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody UpdateOptionRequest request) {
        return settingsService.updateOption(tenantAccess.require(jwt), id, request);
    }

    @DeleteMapping("/options/{id}")
    public ResponseEntity<Void> deleteOption(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        settingsService.deleteOption(tenantAccess.require(jwt), id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/custom-fields")
    public ResponseEntity<CustomFieldDto> createCustomField(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateCustomFieldRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(settingsService.createCustomField(tenantAccess.require(jwt), request));
    }

    @DeleteMapping("/custom-fields/{id}")
    public ResponseEntity<Void> deleteCustomField(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        settingsService.deleteCustomField(tenantAccess.require(jwt), id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/workspace")
    public WorkspaceSettingsDto updateWorkspace(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody UpdateWorkspaceSettingsRequest request) {
        return settingsService.updateWorkspaceSettings(tenantAccess.require(jwt), request);
    }
}
