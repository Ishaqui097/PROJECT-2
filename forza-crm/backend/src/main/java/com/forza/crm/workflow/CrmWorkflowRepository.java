package com.forza.crm.workflow;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface CrmWorkflowRepository extends Repository<CrmWorkflow, UUID> {
    List<CrmWorkflow> findByOrganizationIdOrderByCreatedAtDesc(UUID organizationId);
    List<CrmWorkflow> findByOrganizationIdAndTriggerTypeAndActiveTrue(UUID organizationId, String triggerType);
    Optional<CrmWorkflow> findByIdAndOrganizationId(UUID id, UUID organizationId);
    CrmWorkflow save(CrmWorkflow workflow);
    void delete(CrmWorkflow workflow);
}
