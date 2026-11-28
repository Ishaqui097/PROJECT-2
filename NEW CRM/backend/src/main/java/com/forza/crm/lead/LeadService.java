package com.forza.crm.lead;

import java.util.Set;
import java.util.UUID;
import com.forza.crm.common.PageResponse;
import com.forza.crm.common.PageableFactory;
import com.forza.crm.company.Company;
import com.forza.crm.company.CompanyRepository;
import com.forza.crm.company.CompanyStatus;
import com.forza.crm.contact.Contact;
import com.forza.crm.contact.ContactRepository;
import com.forza.crm.contact.ContactStatus;
import com.forza.crm.contact.ContactTimelineEvent;
import com.forza.crm.contact.ContactTimelineEventRepository;
import com.forza.crm.organization.OrganizationMembershipRepository;
import com.forza.crm.security.TenantAccessService;
import com.forza.crm.security.TenantContext;
import com.forza.crm.workflow.WorkflowEngineService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class LeadService {
    private static final Set<String> SORT_FIELDS = Set.of(
        "firstName", "lastName", "email", "status", "priority", "score", "createdAt", "updatedAt"
    );

    private final LeadRepository leads;
    private final CompanyRepository companies;
    private final ContactRepository contacts;
    private final ContactTimelineEventRepository timelineEvents;
    private final OrganizationMembershipRepository memberships;
    private final PageableFactory pageableFactory;
    private final TenantAccessService tenantAccess;
    private final WorkflowEngineService workflowEngine;

    public LeadService(
        LeadRepository leads,
        CompanyRepository companies,
        ContactRepository contacts,
        ContactTimelineEventRepository timelineEvents,
        OrganizationMembershipRepository memberships,
        PageableFactory pageableFactory,
        TenantAccessService tenantAccess
    ) {
        this(leads, companies, contacts, timelineEvents, memberships, pageableFactory, tenantAccess, null);
    }

    @Autowired
    public LeadService(
        LeadRepository leads,
        CompanyRepository companies,
        ContactRepository contacts,
        ContactTimelineEventRepository timelineEvents,
        OrganizationMembershipRepository memberships,
        PageableFactory pageableFactory,
        TenantAccessService tenantAccess,
        WorkflowEngineService workflowEngine
    ) {
        this.leads = leads;
        this.companies = companies;
        this.contacts = contacts;
        this.timelineEvents = timelineEvents;
        this.memberships = memberships;
        this.pageableFactory = pageableFactory;
        this.tenantAccess = tenantAccess;
        this.workflowEngine = workflowEngine;
    }

    public PageResponse<LeadResponse> list(
        TenantContext tenant,
        String q,
        LeadStatus status,
        LeadPriority priority,
        String source,
        int page,
        int size,
        String sort,
        String direction
    ) {
        Page<Lead> result = leads.search(
            tenant.organizationId(),
            clean(q),
            status,
            priority,
            clean(source),
            pageableFactory.create(page, size, sort, direction, SORT_FIELDS)
        );
        return PageResponse.from(result.map(LeadResponse::from));
    }

    public LeadResponse get(TenantContext tenant, UUID id) {
        return LeadResponse.from(requireLead(tenant, id));
    }

    @Transactional
    public LeadResponse create(TenantContext tenant, LeadRequest request) {
        tenantAccess.requireWrite(tenant);
        String email = clean(request.email());
        if (email != null && leads.existsByOrganizationIdAndEmailIgnoreCase(tenant.organizationId(), email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A lead with this email already exists in your workspace.");
        }
        Company company = requireCompany(tenant, request.companyId());
        String owner = clean(request.ownerSubject());
        if (owner == null) owner = tenant.subject();
        requireOwner(tenant, owner);
        String companyName = company != null ? company.getName() : clean(request.companyName());
        int score = resolveScore(request.score(), email, clean(request.phone()), companyName, clean(request.source()));

        Lead lead = new Lead(
            UUID.randomUUID(),
            tenant.organizationId(),
            company,
            request.firstName().trim(),
            request.lastName().trim(),
            email,
            clean(request.phone()),
            clean(request.jobTitle()),
            companyName,
            clean(request.source()),
            request.status(),
            request.priority(),
            score,
            clean(request.notes()),
            owner
        );
        Lead saved = leads.save(lead);
        if (workflowEngine != null) {
            workflowEngine.fireTrigger(
                tenant.organizationId(), tenant.subject(), "LEAD_CREATED", saved.getPriority().name(),
                "LEAD", saved.getId(), saved.getFirstName() + " " + saved.getLastName(), "/leads/" + saved.getId()
            );
        }
        return LeadResponse.from(saved);
    }

    @Transactional
    public LeadResponse update(TenantContext tenant, UUID id, LeadRequest request) {
        tenantAccess.requireWrite(tenant);
        Lead lead = requireLead(tenant, id);
        if (lead.getStatus() == LeadStatus.CONVERTED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Converted leads cannot be edited.");
        }
        String email = clean(request.email());
        if (email != null && leads.existsByOrganizationIdAndEmailIgnoreCaseAndIdNot(tenant.organizationId(), email, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A lead with this email already exists in your workspace.");
        }
        Company company = requireCompany(tenant, request.companyId());
        String owner = clean(request.ownerSubject());
        if (owner == null) owner = lead.getOwnerSubject() != null ? lead.getOwnerSubject() : tenant.subject();
        requireOwner(tenant, owner);
        String companyName = company != null ? company.getName() : clean(request.companyName());
        int score = resolveScore(request.score(), email, clean(request.phone()), companyName, clean(request.source()));

        lead.update(
            company,
            request.firstName().trim(),
            request.lastName().trim(),
            email,
            clean(request.phone()),
            clean(request.jobTitle()),
            companyName,
            clean(request.source()),
            request.status(),
            request.priority(),
            score,
            clean(request.notes()),
            owner
        );
        Lead saved = leads.save(lead);
        if (workflowEngine != null) {
            workflowEngine.fireTrigger(
                tenant.organizationId(), tenant.subject(), "LEAD_CREATED", saved.getPriority().name(),
                "LEAD", saved.getId(), saved.getFirstName() + " " + saved.getLastName(), "/leads/" + saved.getId()
            );
        }
        return LeadResponse.from(saved);
    }

    @Transactional
    public void delete(TenantContext tenant, UUID id) {
        tenantAccess.requireManager(tenant);
        leads.delete(requireLead(tenant, id));
    }

    @Transactional
    public LeadConvertResponse convert(TenantContext tenant, UUID id, LeadConvertRequest request) {
        tenantAccess.requireWrite(tenant);
        Lead lead = requireLead(tenant, id);
        if (lead.getStatus() == LeadStatus.CONVERTED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This lead has already been converted.");
        }

        Company company = null;
        boolean createdNewCompany = false;
        UUID requestedCompanyId = request != null && request.existingCompanyId() != null
            ? request.existingCompanyId()
            : (lead.getCompany() != null ? lead.getCompany().getId() : null);

        if (requestedCompanyId != null) {
            company = requireCompany(tenant, requestedCompanyId);
        } else if (request != null && request.createCompany()) {
            String targetName = clean(request.companyName());
            if (targetName == null) targetName = clean(lead.getCompanyName());
            if (targetName == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Company name is required when creating a company.");
            }
            Company existing = companies.findFirstByOrganizationIdAndNameIgnoreCase(tenant.organizationId(), targetName).orElse(null);
            if (existing != null) {
                company = existing;
            } else {
                company = companies.save(new Company(
                    UUID.randomUUID(),
                    tenant.organizationId(),
                    targetName,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    lead.getOwnerSubject() != null ? lead.getOwnerSubject() : tenant.subject(),
                    null,
                    CompanyStatus.ACTIVE
                ));
                createdNewCompany = true;
            }
        }

        Contact contact = null;
        boolean createdNewContact = false;
        if (lead.getEmail() != null) {
            contact = contacts.findFirstByOrganizationIdAndEmailIgnoreCase(tenant.organizationId(), lead.getEmail()).orElse(null);
        }
        if (contact == null) {
            contact = contacts.save(new Contact(
                UUID.randomUUID(),
                tenant.organizationId(),
                lead.getFirstName(),
                lead.getLastName(),
                lead.getEmail(),
                lead.getPhone(),
                lead.getJobTitle(),
                lead.getSource(),
                ContactStatus.ACTIVE,
                lead.getNotes(),
                company,
                lead.getOwnerSubject() != null ? lead.getOwnerSubject() : tenant.subject()
            ));
            createdNewContact = true;
            timelineEvents.save(new ContactTimelineEvent(
                UUID.randomUUID(),
                tenant.organizationId(),
                contact.getId(),
                "CREATED",
                "Converted from lead " + lead.getFirstName() + " " + lead.getLastName() + ".",
                tenant.subject()
            ));
        } else if (company != null && contact.getCompany() == null) {
            contact.update(
                contact.getFirstName(),
                contact.getLastName(),
                contact.getEmail(),
                contact.getPhone(),
                contact.getJobTitle(),
                contact.getSource(),
                contact.getStatus(),
                contact.getNotes(),
                company,
                contact.getAssignedUserSubject()
            );
            contact = contacts.save(contact);
            timelineEvents.save(new ContactTimelineEvent(
                UUID.randomUUID(),
                tenant.organizationId(),
                contact.getId(),
                "COMPANY_LINKED",
                "Linked to company " + company.getName() + " via lead conversion.",
                tenant.subject()
            ));
        }

        lead.markConverted(contact.getId(), company != null ? company.getId() : null);
        Lead savedLead = leads.save(lead);
        return new LeadConvertResponse(
            LeadResponse.from(savedLead),
            contact.getId(),
            company != null ? company.getId() : null,
            createdNewContact,
            createdNewCompany
        );
    }

    private Lead requireLead(TenantContext tenant, UUID id) {
        return leads.findByIdAndOrganizationId(id, tenant.organizationId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Lead not found."));
    }

    private Company requireCompany(TenantContext tenant, UUID id) {
        if (id == null) return null;
        return companies.findByIdAndOrganizationId(id, tenant.organizationId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Company not found in this organization."));
    }

    private void requireOwner(TenantContext tenant, String subject) {
        if (subject != null && !subject.isBlank() && !memberships.existsActiveMembership(tenant.organizationId(), subject.trim())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Lead owner must be an active member of this organization.");
        }
    }

    private static int resolveScore(Integer provided, String email, String phone, String companyName, String source) {
        if (provided != null && provided > 0) return Math.min(100, provided);
        int score = 20;
        if (email != null) score += 25;
        if (phone != null) score += 20;
        if (companyName != null) score += 20;
        if (source != null) score += 15;
        return Math.min(100, score);
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
