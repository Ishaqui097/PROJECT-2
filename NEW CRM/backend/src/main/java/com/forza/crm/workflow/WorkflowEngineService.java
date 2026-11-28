package com.forza.crm.workflow;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import com.forza.crm.activity.Activity;
import com.forza.crm.activity.ActivityPriority;
import com.forza.crm.activity.ActivityRepository;
import com.forza.crm.activity.ActivityStatus;
import com.forza.crm.activity.ActivityType;
import com.forza.crm.security.TenantAccessService;
import com.forza.crm.security.TenantContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class WorkflowEngineService {
    private static final Logger log = LoggerFactory.getLogger(WorkflowEngineService.class);

    private final CrmWorkflowRepository workflows;
    private final CrmWorkflowRunRepository runs;
    private final CrmNotificationRepository notifications;
    private final ActivityRepository activities;
    private final TenantAccessService tenantAccess;

    public WorkflowEngineService(
        CrmWorkflowRepository workflows,
        CrmWorkflowRunRepository runs,
        CrmNotificationRepository notifications,
        ActivityRepository activities,
        TenantAccessService tenantAccess
    ) {
        this.workflows = workflows;
        this.runs = runs;
        this.notifications = notifications;
        this.activities = activities;
        this.tenantAccess = tenantAccess;
    }

    public record CreateWorkflowRequest(
        String name,
        String triggerType,
        String conditionValue,
        String actionType,
        String actionPayload
    ) {}

    public record WorkflowBundle(
        List<CrmWorkflow> workflows,
        List<CrmWorkflowRun> recentRuns,
        List<CrmNotification> notifications,
        long unreadNotifications
    ) {}

    @Transactional(readOnly = true)
    public WorkflowBundle listBundle(TenantContext tenant) {
        UUID orgId = tenant.organizationId();
        return new WorkflowBundle(
            workflows.findByOrganizationIdOrderByCreatedAtDesc(orgId),
            runs.findTop25ByOrganizationIdOrderByCreatedAtDesc(orgId),
            notifications.findTop30ByOrganizationIdOrderByCreatedAtDesc(orgId),
            notifications.countByOrganizationIdAndReadFalse(orgId)
        );
    }

    @Transactional
    public CrmWorkflow create(TenantContext tenant, CreateWorkflowRequest req) {
        tenantAccess.requireManager(tenant);
        if (req.name() == null || req.name().isBlank() || req.triggerType() == null || req.actionType() == null || req.actionPayload() == null || req.actionPayload().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Workflow name, trigger, action, and payload are required.");
        }
        return workflows.save(new CrmWorkflow(
            UUID.randomUUID(),
            tenant.organizationId(),
            req.name().trim(),
            req.triggerType().trim().toUpperCase(),
            req.conditionValue() != null && !req.conditionValue().isBlank() ? req.conditionValue().trim().toUpperCase() : null,
            req.actionType().trim().toUpperCase(),
            req.actionPayload().trim(),
            true
        ));
    }

    @Transactional
    public CrmWorkflow toggle(TenantContext tenant, UUID id) {
        tenantAccess.requireManager(tenant);
        CrmWorkflow wf = workflows.findByIdAndOrganizationId(id, tenant.organizationId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Workflow not found."));
        wf.setActive(!wf.isActive());
        return workflows.save(wf);
    }

    @Transactional
    public void delete(TenantContext tenant, UUID id) {
        tenantAccess.requireManager(tenant);
        CrmWorkflow wf = workflows.findByIdAndOrganizationId(id, tenant.organizationId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Workflow not found."));
        workflows.delete(wf);
    }

    @Transactional
    public void markNotificationRead(TenantContext tenant, UUID id) {
        CrmNotification notif = notifications.findByIdAndOrganizationId(id, tenant.organizationId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification not found."));
        notif.markRead();
        notifications.save(notif);
    }

    @Transactional
    public void fireTrigger(
        UUID organizationId,
        String actorSubject,
        String triggerType,
        String conditionMatch,
        String targetEntity,
        UUID targetId,
        String targetLabel,
        String href
    ) {
        List<CrmWorkflow> active = workflows.findByOrganizationIdAndTriggerTypeAndActiveTrue(organizationId, triggerType);
        for (CrmWorkflow wf : active) {
            if (wf.getConditionValue() != null && !wf.getConditionValue().isBlank()) {
                if (conditionMatch == null || !wf.getConditionValue().equalsIgnoreCase(conditionMatch)) {
                    continue;
                }
            }
            try {
                executeAction(wf, organizationId, actorSubject, targetEntity, targetId, targetLabel, href);
                runs.save(new CrmWorkflowRun(
                    UUID.randomUUID(), organizationId, wf.getId(), triggerType, targetEntity, targetId,
                    "SUCCESS", "Executed " + wf.getActionType() + " for " + targetLabel
                ));
            } catch (Exception ex) {
                log.warn("Workflow {} failed for {} {}: {}", wf.getName(), targetEntity, targetId, ex.getMessage());
                runs.save(new CrmWorkflowRun(
                    UUID.randomUUID(), organizationId, wf.getId(), triggerType, targetEntity, targetId,
                    "FAILED", ex.getMessage() != null ? ex.getMessage() : "Execution failed"
                ));
            }
        }
    }

    private void executeAction(
        CrmWorkflow wf, UUID organizationId, String actorSubject,
        String targetEntity, UUID targetId, String targetLabel, String href
    ) {
        String resolvedText = wf.getActionPayload().replace("{{name}}", targetLabel != null ? targetLabel : targetEntity);
        switch (wf.getActionType()) {
            case "CREATE_FOLLOWUP_TASK" -> activities.save(new Activity(
                UUID.randomUUID(),
                organizationId,
                ActivityType.FOLLOW_UP,
                resolvedText.length() > 180 ? resolvedText.substring(0, 180) : resolvedText,
                "Automated task from workflow: " + wf.getName(),
                ActivityStatus.OPEN,
                ActivityPriority.HIGH,
                Instant.now().plus(1, ChronoUnit.DAYS),
                actorSubject,
                "CONTACT".equals(targetEntity) ? targetId : null,
                "COMPANY".equals(targetEntity) ? targetId : null,
                "LEAD".equals(targetEntity) ? targetId : null,
                "DEAL".equals(targetEntity) ? targetId : null
            ));
            case "CREATE_NOTIFICATION" -> notifications.save(new CrmNotification(
                UUID.randomUUID(),
                organizationId,
                actorSubject,
                wf.getName(),
                resolvedText,
                href
            ));
            default -> throw new IllegalArgumentException("Unsupported workflow action: " + wf.getActionType());
        }
    }
}
