package com.forza.crm.settings;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface CrmWorkspaceSettingsRepository extends Repository<CrmWorkspaceSettings, UUID> {
    Optional<CrmWorkspaceSettings> findByOrganizationId(UUID organizationId);
    CrmWorkspaceSettings save(CrmWorkspaceSettings settings);
}
