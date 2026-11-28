package com.forza.crm.settings;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface CrmCustomFieldRepository extends Repository<CrmCustomField, UUID> {
    List<CrmCustomField> findByOrganizationIdOrderByEntityTypeAscLabelAsc(UUID organizationId);
    Optional<CrmCustomField> findByIdAndOrganizationId(UUID id, UUID organizationId);
    boolean existsByOrganizationIdAndEntityTypeAndFieldKeyIgnoreCase(UUID organizationId, String entityType, String fieldKey);
    CrmCustomField save(CrmCustomField field);
    void delete(CrmCustomField field);
}
