package com.forza.crm.company;

import java.util.Set;
import java.util.UUID;
import com.forza.crm.common.PageResponse;
import com.forza.crm.common.PageableFactory;
import com.forza.crm.contact.Contact;
import com.forza.crm.contact.ContactRepository;
import com.forza.crm.contact.ContactResponse;
import com.forza.crm.contact.ContactTimelineEvent;
import com.forza.crm.contact.ContactTimelineEventRepository;
import com.forza.crm.organization.OrganizationMembershipRepository;
import com.forza.crm.security.TenantAccessService;
import com.forza.crm.security.TenantContext;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class CompanyService {
    private static final Set<String> SORT_FIELDS = Set.of("name", "industry", "companySize", "city", "status", "createdAt", "updatedAt");
    private final CompanyRepository companies;
    private final ContactRepository contacts;
    private final OrganizationMembershipRepository memberships;
    private final ContactTimelineEventRepository timelineEvents;
    private final PageableFactory pageableFactory;
    private final TenantAccessService tenantAccess;

    public CompanyService(CompanyRepository companies, ContactRepository contacts,
            OrganizationMembershipRepository memberships, ContactTimelineEventRepository timelineEvents,
            PageableFactory pageableFactory, TenantAccessService tenantAccess) {
        this.companies = companies; this.contacts = contacts; this.memberships = memberships;
        this.timelineEvents = timelineEvents; this.pageableFactory = pageableFactory; this.tenantAccess = tenantAccess;
    }

    public PageResponse<CompanyResponse> list(TenantContext tenant, String q, CompanyStatus status, String industry,
                                               int page, int size, String sort, String direction) {
        Page<Company> result = companies.search(tenant.organizationId(), clean(q), status, clean(industry),
            pageableFactory.create(page, size, sort, direction, SORT_FIELDS));
        return PageResponse.from(result.map(company -> CompanyResponse.from(
            company, contacts.countByOrganizationIdAndCompany_Id(tenant.organizationId(), company.getId())
        )));
    }

    public CompanyResponse get(TenantContext tenant, UUID id) {
        Company company = requireCompany(tenant, id);
        long count = contacts.countByOrganizationIdAndCompany_Id(tenant.organizationId(), company.getId());
        return CompanyResponse.from(company, count);
    }

    @Transactional
    public CompanyResponse create(TenantContext tenant, CompanyRequest request) {
        tenantAccess.requireWrite(tenant);
        String owner = clean(request.ownerSubject());
        if (owner == null) owner = tenant.subject();
        requireOwner(tenant, owner);
        Company company = new Company(UUID.randomUUID(), tenant.organizationId(), request.name().trim(), clean(request.website()),
            clean(request.industry()), request.companySize(), clean(request.phone()), clean(request.address()),
            clean(request.city()), clean(request.state()), clean(request.country()), owner,
            clean(request.description()), request.status());
        return CompanyResponse.from(companies.save(company), 0L);
    }

    @Transactional
    public CompanyResponse update(TenantContext tenant, UUID id, CompanyRequest request) {
        tenantAccess.requireWrite(tenant);
        Company company = requireCompany(tenant, id);
        String owner = clean(request.ownerSubject());
        if (owner == null) owner = company.getOwnerSubject() != null ? company.getOwnerSubject() : tenant.subject();
        requireOwner(tenant, owner);
        company.update(request.name().trim(), clean(request.website()), clean(request.industry()), request.companySize(),
            clean(request.phone()), clean(request.address()), clean(request.city()), clean(request.state()),
            clean(request.country()), owner, clean(request.description()), request.status());
        long count = contacts.countByOrganizationIdAndCompany_Id(tenant.organizationId(), company.getId());
        return CompanyResponse.from(companies.save(company), count);
    }

    @Transactional
    public ContactResponse associateContact(TenantContext tenant, UUID companyId, UUID contactId) {
        tenantAccess.requireWrite(tenant);
        Company company = requireCompany(tenant, companyId);
        Contact contact = contacts.findByIdAndOrganizationId(contactId, tenant.organizationId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Contact not found."));
        Company previous = contact.getCompany();
        contact.update(contact.getFirstName(), contact.getLastName(), contact.getEmail(), contact.getPhone(),
            contact.getJobTitle(), contact.getSource(), contact.getStatus(), contact.getNotes(), company,
            contact.getAssignedUserSubject());
        Contact saved = contacts.save(contact);
        if (previous == null || !previous.getId().equals(company.getId())) {
            timelineEvents.save(new ContactTimelineEvent(UUID.randomUUID(), tenant.organizationId(), saved.getId(),
                "COMPANY_LINKED", "Associated with company " + company.getName() + ".", tenant.subject()));
        }
        return ContactResponse.from(saved);
    }

    @Transactional
    public ContactResponse removeContactAssociation(TenantContext tenant, UUID companyId, UUID contactId) {
        tenantAccess.requireWrite(tenant);
        Company company = requireCompany(tenant, companyId);
        Contact contact = contacts.findByIdAndOrganizationId(contactId, tenant.organizationId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Contact not found."));
        if (contact.getCompany() != null && contact.getCompany().getId().equals(company.getId())) {
            contact.update(contact.getFirstName(), contact.getLastName(), contact.getEmail(), contact.getPhone(),
                contact.getJobTitle(), contact.getSource(), contact.getStatus(), contact.getNotes(), null,
                contact.getAssignedUserSubject());
            Contact saved = contacts.save(contact);
            timelineEvents.save(new ContactTimelineEvent(UUID.randomUUID(), tenant.organizationId(), saved.getId(),
                "COMPANY_UNLINKED", "Removed association with company " + company.getName() + ".", tenant.subject()));
            return ContactResponse.from(saved);
        }
        return ContactResponse.from(contact);
    }

    @Transactional
    public void delete(TenantContext tenant, UUID id) {
        tenantAccess.requireManager(tenant);
        Company company = requireCompany(tenant, id);
        if (contacts.existsByOrganizationIdAndCompany_Id(tenant.organizationId(), id))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This company still has contacts. Reassign or delete them before deleting the company.");
        companies.delete(company);
    }

    private Company requireCompany(TenantContext tenant, UUID id) {
        return companies.findByIdAndOrganizationId(id, tenant.organizationId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Company not found."));
    }
    private void requireOwner(TenantContext tenant, String subject) {
        if (subject != null && !subject.isBlank() && !memberships.existsActiveMembership(tenant.organizationId(), subject.trim()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Company owner must be an active member of this organization.");
    }
    private static String clean(String value) { return value == null || value.isBlank() ? null : value.trim(); }
}
