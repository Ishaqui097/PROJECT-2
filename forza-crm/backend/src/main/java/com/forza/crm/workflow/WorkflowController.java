package com.forza.crm.workflow;

import java.util.UUID;
import com.forza.crm.security.TenantAccessService;
import com.forza.crm.workflow.WorkflowEngineService.CreateWorkflowRequest;
import com.forza.crm.workflow.WorkflowEngineService.WorkflowBundle;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/workflows")
public class WorkflowController {
    private final WorkflowEngineService service;
    private final TenantAccessService tenantAccess;

    public WorkflowController(WorkflowEngineService service, TenantAccessService tenantAccess) {
        this.service = service;
        this.tenantAccess = tenantAccess;
    }

    @GetMapping
    public WorkflowBundle list(@AuthenticationPrincipal Jwt jwt) {
        return service.listBundle(tenantAccess.require(jwt));
    }

    @PostMapping
    public ResponseEntity<CrmWorkflow> create(@AuthenticationPrincipal Jwt jwt, @RequestBody CreateWorkflowRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(tenantAccess.require(jwt), request));
    }

    @PostMapping("/{id}/toggle")
    public CrmWorkflow toggle(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return service.toggle(tenantAccess.require(jwt), id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        service.delete(tenantAccess.require(jwt), id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/notifications/{id}/read")
    public ResponseEntity<Void> markRead(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        service.markNotificationRead(tenantAccess.require(jwt), id);
        return ResponseEntity.noContent().build();
    }
}
