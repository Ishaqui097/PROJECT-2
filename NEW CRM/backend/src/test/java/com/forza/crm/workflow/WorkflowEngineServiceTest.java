package com.forza.crm.workflow;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;
import com.forza.crm.activity.Activity;
import com.forza.crm.activity.ActivityRepository;
import com.forza.crm.security.TenantAccessService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class WorkflowEngineServiceTest {
    @Mock CrmWorkflowRepository workflows;
    @Mock CrmWorkflowRunRepository runs;
    @Mock CrmNotificationRepository notifications;
    @Mock ActivityRepository activities;
    @Mock TenantAccessService tenantAccess;

    WorkflowEngineService service;
    UUID orgId;

    @BeforeEach
    void setUp() {
        orgId = UUID.randomUUID();
        service = new WorkflowEngineService(workflows, runs, notifications, activities, tenantAccess);
    }

    @Test
    void firesWorkflowAndCreatesFollowupActivityAndRunLog() {
        UUID wfId = UUID.randomUUID();
        UUID leadId = UUID.randomUUID();
        CrmWorkflow wf = new CrmWorkflow(
            wfId, orgId, "New Lead Follow-up", "LEAD_CREATED", "HIGH",
            "CREATE_FOLLOWUP_TASK", "Call {{name}} ASAP", true
        );
        when(workflows.findByOrganizationIdAndTriggerTypeAndActiveTrue(orgId, "LEAD_CREATED"))
            .thenReturn(List.of(wf));

        service.fireTrigger(orgId, "owner-1", "LEAD_CREATED", "HIGH", "LEAD", leadId, "Meera Nair", "/leads/" + leadId);

        verify(activities).save(any(Activity.class));
        verify(runs).save(any(CrmWorkflowRun.class));
    }
}
