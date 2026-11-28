package com.forza.crm.deal;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import com.forza.crm.common.PageResponse;
import com.forza.crm.common.PageableFactory;
import com.forza.crm.company.Company;
import com.forza.crm.company.CompanyRepository;
import com.forza.crm.contact.Contact;
import com.forza.crm.contact.ContactRepository;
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
public class DealService {
    private static final Set<String> SORT_FIELDS = Set.of(
        "title", "stage", "amount", "probability", "expectedCloseDate", "createdAt", "updatedAt"
    );

    private final DealRepository deals;
    private final CompanyRepository companies;
    private final ContactRepository contacts;
    private final OrganizationMembershipRepository memberships;
    private final PageableFactory pageableFactory;
    private final TenantAccessService tenantAccess;
    private final WorkflowEngineService workflowEngine;

    @Autowired
    public DealService(
        DealRepository deals,
        CompanyRepository companies,
        ContactRepository contacts,
        OrganizationMembershipRepository memberships,
        PageableFactory pageableFactory,
        TenantAccessService tenantAccess,
        WorkflowEngineService workflowEngine
    ) {
        this.deals = deals;
        this.companies = companies;
        this.contacts = contacts;
        this.memberships = memberships;
        this.pageableFactory = pageableFactory;
        this.tenantAccess = tenantAccess;
        this.workflowEngine = workflowEngine;
    }

    public PageResponse<DealResponse> list(
        TenantContext tenant,
        String q,
        DealStage stage,
        String pipelineName,
        int page,
        int size,
        String sort,
        String direction
    ) {
        Page<Deal> result = deals.search(
            tenant.organizationId(),
            clean(q),
            stage,
            clean(pipelineName),
            pageableFactory.create(page, size, sort, direction, SORT_FIELDS)
        );
        return PageResponse.from(result.map(DealResponse::from));
    }

    public List<DealResponse> listAllForBoard(TenantContext tenant) {
        return deals.findByOrganizationIdOrderByUpdatedAtDesc(tenant.organizationId())
            .stream()
            .map(DealResponse::from)
            .toList();
    }

    public DealResponse get(TenantContext tenant, UUID id) {
        return DealResponse.from(requireDeal(tenant, id));
    }

    @Transactional
    public DealResponse create(TenantContext tenant, DealRequest request) {
        tenantAccess.requireWrite(tenant);
        Company company = requireCompany(tenant, request.companyId());
        Contact contact = requireContact(tenant, request.contactId());
        String owner = clean(request.ownerSubject());
        if (owner == null) owner = tenant.subject();
        requireOwner(tenant, owner);

        int probability = request.probability() != null ? request.probability() : request.stage().defaultProbability();
        String pipeline = clean(request.pipelineName());
        if (pipeline == null) pipeline = "Sales Pipeline";
        String currency = clean(request.currency());
        if (currency == null) currency = "USD";

        Deal deal = new Deal(
            UUID.randomUUID(),
            tenant.organizationId(),
            company,
            contact,
            request.title().trim(),
            pipeline,
            request.stage(),
            request.amount() != null ? request.amount() : BigDecimal.ZERO,
            currency.toUpperCase(),
            probability,
            request.expectedCloseDate(),
            owner,
            clean(request.lossReason()),
            clean(request.notes())
        );
        return DealResponse.from(deals.save(deal));
    }

    @Transactional
    public DealResponse update(TenantContext tenant, UUID id, DealRequest request) {
        tenantAccess.requireWrite(tenant);
        Deal deal = requireDeal(tenant, id);
        Company company = requireCompany(tenant, request.companyId());
        Contact contact = requireContact(tenant, request.contactId());
        String owner = clean(request.ownerSubject());
        if (owner == null) owner = deal.getOwnerSubject() != null ? deal.getOwnerSubject() : tenant.subject();
        requireOwner(tenant, owner);

        int probability = request.probability() != null ? request.probability() : request.stage().defaultProbability();
        String pipeline = clean(request.pipelineName());
        if (pipeline == null) pipeline = deal.getPipelineName();
        String currency = clean(request.currency());
        if (currency == null) currency = deal.getCurrency();

        deal.update(
            company,
            contact,
            request.title().trim(),
            pipeline,
            request.stage(),
            request.amount() != null ? request.amount() : BigDecimal.ZERO,
            currency.toUpperCase(),
            probability,
            request.expectedCloseDate(),
            owner,
            clean(request.lossReason()),
            clean(request.notes())
        );
        return DealResponse.from(deals.save(deal));
    }

    @Transactional
    public DealResponse moveStage(TenantContext tenant, UUID id, DealStage stage, String lossReason) {
        tenantAccess.requireWrite(tenant);
        Deal deal = requireDeal(tenant, id);
        deal.moveStage(stage, lossReason);
        Deal saved = deals.save(deal);
        if (workflowEngine != null) {
            workflowEngine.fireTrigger(
                tenant.organizationId(), tenant.subject(), "DEAL_STAGE_CHANGED", stage.name(),
                "DEAL", saved.getId(), saved.getTitle(), "/deals/" + saved.getId()
            );
        }
        return DealResponse.from(saved);
    }

    @Transactional
    public void delete(TenantContext tenant, UUID id) {
        tenantAccess.requireManager(tenant);
        deals.delete(requireDeal(tenant, id));
    }

    private Deal requireDeal(TenantContext tenant, UUID id) {
        return deals.findByIdAndOrganizationId(id, tenant.organizationId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Deal not found."));
    }

    private Company requireCompany(TenantContext tenant, UUID id) {
        if (id == null) return null;
        return companies.findByIdAndOrganizationId(id, tenant.organizationId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Company not found in this organization."));
    }

    private Contact requireContact(TenantContext tenant, UUID id) {
        if (id == null) return null;
        return contacts.findByIdAndOrganizationId(id, tenant.organizationId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Contact not found in this organization."));
    }

    private void requireOwner(TenantContext tenant, String subject) {
        if (subject != null && !subject.isBlank() && !memberships.existsActiveMembership(tenant.organizationId(), subject.trim())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Deal owner must be an active member of this organization.");
        }
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
