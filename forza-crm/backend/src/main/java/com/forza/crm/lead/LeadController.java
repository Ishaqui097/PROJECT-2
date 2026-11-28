package com.forza.crm.lead;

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
@RequestMapping("/api/v1/leads")
public class LeadController {
    private final LeadService leads;
    private final TenantAccessService tenantAccess;

    public LeadController(LeadService leads, TenantAccessService tenantAccess) {
        this.leads = leads;
        this.tenantAccess = tenantAccess;
    }

    @GetMapping
    public PageResponse<LeadResponse> list(
        @AuthenticationPrincipal Jwt jwt,
        @RequestParam(required = false) @Size(max = 160) String q,
        @RequestParam(required = false) LeadStatus status,
        @RequestParam(required = false) LeadPriority priority,
        @RequestParam(required = false) @Size(max = 80) String source,
        @RequestParam(defaultValue = "0") @Min(0) int page,
        @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
        @RequestParam(defaultValue = "updatedAt") String sort,
        @RequestParam(defaultValue = "desc") String direction
    ) {
        return leads.list(tenantAccess.require(jwt), q, status, priority, source, page, size, sort, direction);
    }

    @GetMapping("/{id}")
    public LeadResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return leads.get(tenantAccess.require(jwt), id);
    }

    @PostMapping
    public ResponseEntity<LeadResponse> create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody LeadRequest request) {
        LeadResponse created = leads.create(tenantAccess.require(jwt), request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    public LeadResponse update(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody LeadRequest request) {
        return leads.update(tenantAccess.require(jwt), id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        leads.delete(tenantAccess.require(jwt), id);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }

    @PostMapping("/{id}/convert")
    public LeadConvertResponse convert(
        @AuthenticationPrincipal Jwt jwt,
        @PathVariable UUID id,
        @Valid @RequestBody(required = false) LeadConvertRequest request
    ) {
        return leads.convert(tenantAccess.require(jwt), id, request);
    }
}
