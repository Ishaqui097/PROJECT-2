package com.forza.crm.workflow;

import java.util.List;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface CrmWorkflowRunRepository extends Repository<CrmWorkflowRun, UUID> {
    List<CrmWorkflowRun> findTop25ByOrganizationIdOrderByCreatedAtDesc(UUID organizationId);
    CrmWorkflowRun save(CrmWorkflowRun run);
}
