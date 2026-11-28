package com.forza.crm.workflow;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface CrmNotificationRepository extends Repository<CrmNotification, UUID> {
    List<CrmNotification> findTop30ByOrganizationIdOrderByCreatedAtDesc(UUID organizationId);
    long countByOrganizationIdAndReadFalse(UUID organizationId);
    Optional<CrmNotification> findByIdAndOrganizationId(UUID id, UUID organizationId);
    CrmNotification save(CrmNotification notification);
}
