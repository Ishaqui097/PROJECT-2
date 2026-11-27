package com.forza.crm.contact;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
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
    private final ContactTimelineEventRepository timelineEvents;
    private final PageableFactory pageableFactory;
    private final TenantAccessService tenantAccess;

    public ContactService(ContactRepository contacts, CompanyRepository companies,
            OrganizationMembershipRepository memberships, ContactTimelineEventRepository timelineEvents,
            PageableFactory pageableFactory, TenantAccessService tenantAccess) {
        this.contacts = contacts; this.companies = companies; this.memberships = memberships;
        this.timelineEvents = timelineEvents; this.pageableFactory = pageableFactory; this.tenantAccess = tenantAccess;
    }

    public PageResponse<ContactResponse> list(TenantContext tenant, String q, ContactStatus status, UUID companyId,
                                               int page, int size, String sort, String direction) {
        if (companyId != null && !companies.existsByOrganizationIdAndId(tenant.organizationId(), companyId)) notFound("Company");
        Page<Contact> result = contacts.search(tenant.organizationId(), clean(q), status, companyId,
            pageableFactory.create(page, size, sort, direction, SORT_FIELDS));
        return PageResponse.from(result.map(ContactResponse::from));
    }

    public ContactResponse get(TenantContext tenant, UUID id) { return ContactResponse.from(requireContact(tenant, id)); }

    public List<ContactTimelineEventResponse> timeline(TenantContext tenant, UUID id) {
        requireContact(tenant, id);
        return timelineEvents.findTop50ByOrganizationIdAndContactIdOrderByCreatedAtDesc(tenant.organizationId(), id)
            .stream()
            .map(ContactTimelineEventResponse::from)
            .toList();
    }

    @Transactional
    public ContactResponse create(TenantContext tenant, ContactRequest request) {
        tenantAccess.requireWrite(tenant);
        String email = clean(request.email());
        if (email != null && contacts.existsByOrganizationIdAndEmailIgnoreCase(tenant.organizationId(), email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A contact with this email already exists in your workspace.");
        }
        Company company = requireCompany(tenant, request.companyId());
        String assignee = clean(request.assignedUserSubject());
        if (assignee == null) assignee = tenant.subject();
        requireAssignee(tenant, assignee);
        Contact contact = new Contact(UUID.randomUUID(), tenant.organizationId(), request.firstName().trim(), request.lastName().trim(),
            email, clean(request.phone()), clean(request.jobTitle()), clean(request.source()), request.status(),
            clean(request.notes()), company, assignee);
        Contact saved = contacts.save(contact);
        recordEvent(tenant, saved.getId(), "CREATED", "Contact created" + (company != null ? " and linked to " + company.getName() : "") + ".");
        return ContactResponse.from(saved);
    }

    @Transactional
    public ContactResponse update(TenantContext tenant, UUID id, ContactRequest request) {
        tenantAccess.requireWrite(tenant);
        Contact contact = requireContact(tenant, id);
        String email = clean(request.email());
        if (email != null && contacts.existsByOrganizationIdAndEmailIgnoreCaseAndIdNot(tenant.organizationId(), email, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A contact with this email already exists in your workspace.");
        }
        Company previousCompany = contact.getCompany();
        String previousAssignee = contact.getAssignedUserSubject();
        Company company = requireCompany(tenant, request.companyId());
        String assignee = clean(request.assignedUserSubject());
        requireAssignee(tenant, assignee);
        contact.update(request.firstName().trim(), request.lastName().trim(), email, clean(request.phone()),
            clean(request.jobTitle()), clean(request.source()), request.status(), clean(request.notes()), company, assignee);
        Contact saved = contacts.save(contact);
        UUID prevCompanyId = previousCompany == null ? null : previousCompany.getId();
        UUID nextCompanyId = company == null ? null : company.getId();
        if (!Objects.equals(prevCompanyId, nextCompanyId)) {
            String summary = company != null
                ? "Associated with company " + company.getName() + "."
                : "Removed association with company " + previousCompany.getName() + ".";
            recordEvent(tenant, saved.getId(), company != null ? "COMPANY_LINKED" : "COMPANY_UNLINKED", summary);
        } else if (!Objects.equals(previousAssignee, assignee)) {
            recordEvent(tenant, saved.getId(), "OWNER_CHANGED",
                assignee != null ? "Owner updated to " + assignee + "." : "Contact unassigned.");
        } else {
            recordEvent(tenant, saved.getId(), "UPDATED", "Contact details updated.");
        }
        return ContactResponse.from(saved);
    }

    private void recordEvent(TenantContext tenant, UUID contactId, String eventType, String summary) {
        timelineEvents.save(new ContactTimelineEvent(UUID.randomUUID(), tenant.organizationId(), contactId, eventType, summary, tenant.subject()));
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
