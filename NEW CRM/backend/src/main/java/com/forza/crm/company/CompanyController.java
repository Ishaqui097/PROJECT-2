package com.forza.crm.company;

import java.net.URI;
import java.util.UUID;
import com.forza.crm.common.PageResponse;
import com.forza.crm.contact.ContactResponse;
import com.forza.crm.contact.ContactService;
import com.forza.crm.contact.ContactStatus;
import com.forza.crm.security.TenantAccessService;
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
@RequestMapping("/api/v1/companies")
public class CompanyController {
    private final CompanyService companies;
    private final ContactService contacts;
    private final TenantAccessService tenantAccess;
    public CompanyController(CompanyService companies, ContactService contacts, TenantAccessService tenantAccess) {
        this.companies = companies; this.contacts = contacts; this.tenantAccess = tenantAccess;
    }

    @GetMapping
    public PageResponse<CompanyResponse> list(@AuthenticationPrincipal Jwt jwt,
        @RequestParam(required = false) @Size(max = 160) String q, @RequestParam(required = false) CompanyStatus status,
        @RequestParam(required = false) @Size(max = 120) String industry, @RequestParam(defaultValue = "0") @Min(0) int page,
        @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size, @RequestParam(defaultValue = "name") String sort,
        @RequestParam(defaultValue = "asc") String direction) {
        return companies.list(tenantAccess.require(jwt), q, status, industry, page, size, sort, direction);
    }

    @GetMapping("/{id}")
    public CompanyResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return companies.get(tenantAccess.require(jwt), id);
    }

    @GetMapping("/{id}/contacts")
    public PageResponse<ContactResponse> contacts(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
        @RequestParam(required = false) String q, @RequestParam(required = false) ContactStatus status,
        @RequestParam(defaultValue = "0") @Min(0) int page, @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
        @RequestParam(defaultValue = "lastName") String sort, @RequestParam(defaultValue = "asc") String direction) {
        return contacts.list(tenantAccess.require(jwt), q, status, id, page, size, sort, direction);
    }

    @PostMapping("/{id}/contacts/{contactId}")
    public ContactResponse associateContact(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @PathVariable UUID contactId) {
        return companies.associateContact(tenantAccess.require(jwt), id, contactId);
    }

    @DeleteMapping("/{id}/contacts/{contactId}")
    public ContactResponse removeContactAssociation(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @PathVariable UUID contactId) {
        return companies.removeContactAssociation(tenantAccess.require(jwt), id, contactId);
    }

    @PostMapping
    public ResponseEntity<CompanyResponse> create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CompanyRequest request) {
        CompanyResponse created = companies.create(tenantAccess.require(jwt), request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    public CompanyResponse update(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody CompanyRequest request) {
        return companies.update(tenantAccess.require(jwt), id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        companies.delete(tenantAccess.require(jwt), id);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }
}
