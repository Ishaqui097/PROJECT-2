package com.forza.crm.settings;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface CrmConfigOptionRepository extends Repository<CrmConfigOption, UUID> {
    List<CrmConfigOption> findByOrganizationIdOrderByCategoryAscSortOrderAsc(UUID organizationId);
    Optional<CrmConfigOption> findByIdAndOrganizationId(UUID id, UUID organizationId);
    boolean existsByOrganizationIdAndCategoryAndOptionKeyIgnoreCase(UUID organizationId, String category, String optionKey);
    long countByOrganizationId(UUID organizationId);
    CrmConfigOption save(CrmConfigOption option);
    void delete(CrmConfigOption option);
}
