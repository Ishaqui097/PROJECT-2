package com.forza.crm.contact;

import java.util.UUID;
import java.util.Set;
import com.forza.crm.common.PageResponse;
import com.forza.crm.common.PageableFactory;
import com.forza.crm.company.Company;
import com.forza.crm.company.CompanyRepository;
import com.forza.crm.security.TenantAccessService;
import com.forza.crm.security.TenantContext;
import com.forza.crm.organization.OrganizationMembershipRepository;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class ContactService {
    private static final Set<String> SORT_FIELDS = Set.of("firstName", "lastName", "email", "jobTitle", "status", "createdAt", "updatedAt");
    private final ContactRepository contacts;
    private final CompanyRepository companies;
    private final OrganizationMembershipRepository memberships;
    private final PageableFactory pageableFactory;
    private final TenantAccessService tenantAccess;

    public ContactService(ContactRepository contacts, CompanyRepository companies,
            OrganizationMembershipRepository memberships, PageableFactory pageableFactory, TenantAccessService tenantAccess) {
        this.contacts = contacts; this.companies = companies; this.memberships = memberships;
        this.pageableFactory = pageableFactory; this.tenantAccess = tenantAccess;
    }

    public PageResponse<ContactResponse> list(TenantContext tenant, String q, ContactStatus status, UUID companyId,
                                               int page, int size, String sort, String direction) {
        if (companyId != null && !companies.existsByOrganizationIdAndId(tenant.organizationId(), companyId)) notFound("Company");
        Page<Contact> result = contacts.search(tenant.organizationId(), clean(q), status, companyId,
            pageableFactory.create(page, size, sort, direction, SORT_FIELDS));
        return PageResponse.from(result.map(ContactResponse::from));
    }

    public ContactResponse get(TenantContext tenant, UUID id) { return ContactResponse.from(requireContact(tenant, id)); }

    @Transactional
    public ContactResponse create(TenantContext tenant, ContactRequest request) {
        tenantAccess.requireWrite(tenant);
        Company company = requireCompany(tenant, request.companyId());
        requireAssignee(tenant, request.assignedUserSubject());
        Contact contact = new Contact(UUID.randomUUID(), tenant.organizationId(), request.firstName().trim(), request.lastName().trim(),
            clean(request.email()), clean(request.phone()), clean(request.jobTitle()), clean(request.source()), request.status(),
            clean(request.notes()), company, clean(request.assignedUserSubject()));
        return ContactResponse.from(contacts.save(contact));
    }

    @Transactional
    public ContactResponse update(TenantContext tenant, UUID id, ContactRequest request) {
        tenantAccess.requireWrite(tenant);
        Contact contact = requireContact(tenant, id);
        Company company = requireCompany(tenant, request.companyId());
        requireAssignee(tenant, request.assignedUserSubject());
        contact.update(request.firstName().trim(), request.lastName().trim(), clean(request.email()), clean(request.phone()),
            clean(request.jobTitle()), clean(request.source()), request.status(), clean(request.notes()), company,
            clean(request.assignedUserSubject()));
        return ContactResponse.from(contacts.save(contact));
    }

    @Transactional
    public void delete(TenantContext tenant, UUID id) {
        tenantAccess.requireManager(tenant);
        contacts.delete(requireContact(tenant, id));
    }

    private Contact requireContact(TenantContext tenant, UUID id) {
        return contacts.findByIdAndOrganizationId(id, tenant.organizationId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Contact not found."));
    }
    private Company requireCompany(TenantContext tenant, UUID id) {
        if (id == null) return null;
        return companies.findByIdAndOrganizationId(id, tenant.organizationId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Company not found in this organization."));
    }
    private void requireAssignee(TenantContext tenant, String subject) {
        if (subject != null && !subject.isBlank() && !memberships.existsActiveMembership(tenant.organizationId(), subject.trim()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Assigned user must be an active member of this organization.");
    }
    private static String clean(String value) { return value == null || value.isBlank() ? null : value.trim(); }
    private static void notFound(String type) { throw new ResponseStatusException(HttpStatus.NOT_FOUND, type + " not found in this organization."); }
}
