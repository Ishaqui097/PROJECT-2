package com.forza.crm.contact;

import java.net.URI;
import java.util.List;
import java.util.UUID;
import com.forza.crm.common.PageResponse;
import com.forza.crm.security.TenantAccessService;
import com.forza.crm.security.TenantContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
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
@RequestMapping("/api/v1/contacts")
public class ContactController {
    private final ContactService contacts;
    private final TenantAccessService tenantAccess;
    public ContactController(ContactService contacts, TenantAccessService tenantAccess) { this.contacts = contacts; this.tenantAccess = tenantAccess; }

    @GetMapping
    public PageResponse<ContactResponse> list(@AuthenticationPrincipal Jwt jwt,
        @RequestParam(required = false) @Size(max = 160) String q, @RequestParam(required = false) ContactStatus status,
        @RequestParam(required = false) UUID companyId, @RequestParam(defaultValue = "0") @Min(0) int page,
        @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size, @RequestParam(defaultValue = "updatedAt") String sort,
        @RequestParam(defaultValue = "desc") String direction) {
        return contacts.list(tenantAccess.require(jwt), q, status, companyId, page, size, sort, direction);
    }

    @GetMapping("/{id}")
    public ContactResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return contacts.get(tenantAccess.require(jwt), id);
    }

    @GetMapping("/{id}/timeline")
    public List<ContactTimelineEventResponse> timeline(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return contacts.timeline(tenantAccess.require(jwt), id);
    }

    @PostMapping
    public ResponseEntity<ContactResponse> create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ContactRequest request) {
        ContactResponse created = contacts.create(tenantAccess.require(jwt), request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    public ContactResponse update(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody ContactRequest request) {
        return contacts.update(tenantAccess.require(jwt), id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        contacts.delete(tenantAccess.require(jwt), id);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }
}
