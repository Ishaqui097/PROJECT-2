package com.forza.crm.activity;

import java.net.URI;
import java.util.UUID;
import com.forza.crm.common.PageResponse;
import com.forza.crm.security.TenantAccessService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@Validated
@RestController
@RequestMapping("/api/v1/activities")
public class ActivityController {
    private final ActivityService activities;
    private final TenantAccessService tenantAccess;

    public ActivityController(ActivityService activities, TenantAccessService tenantAccess) {
        this.activities = activities;
        this.tenantAccess = tenantAccess;
    }

    @GetMapping
    public PageResponse<ActivityResponse> list(
        @AuthenticationPrincipal Jwt jwt,
        @RequestParam(required = false) @Size(max = 160) String q,
        @RequestParam(required = false) ActivityType type,
        @RequestParam(required = false) ActivityStatus status,
        @RequestParam(required = false) ActivityPriority priority,
        @RequestParam(defaultValue = "0") @Min(0) int page,
        @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
        @RequestParam(defaultValue = "updatedAt") String sort,
        @RequestParam(defaultValue = "desc") String direction
    ) {
        return activities.list(tenantAccess.require(jwt), q, type, status, priority, page, size, sort, direction);
    }

    @GetMapping("/{id}")
    public ActivityResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return activities.get(tenantAccess.require(jwt), id);
    }

    @PostMapping
    public ResponseEntity<ActivityResponse> create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ActivityRequest request) {
        ActivityResponse created = activities.create(tenantAccess.require(jwt), request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    public ActivityResponse update(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody ActivityRequest request) {
        return activities.update(tenantAccess.require(jwt), id, request);
    }

    @PostMapping("/{id}/complete")
    public ActivityResponse complete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return activities.complete(tenantAccess.require(jwt), id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        activities.delete(tenantAccess.require(jwt), id);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }
}
