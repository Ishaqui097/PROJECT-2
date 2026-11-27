package com.forza.crm.company;

import java.util.Set;
import java.util.UUID;
import com.forza.crm.common.PageResponse;
import com.forza.crm.common.PageableFactory;
import com.forza.crm.contact.ContactRepository;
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
    private final PageableFactory pageableFactory;
    private final TenantAccessService tenantAccess;

    public CompanyService(CompanyRepository companies, ContactRepository contacts, PageableFactory pageableFactory, TenantAccessService tenantAccess) {
        this.companies = companies; this.contacts = contacts; this.pageableFactory = pageableFactory; this.tenantAccess = tenantAccess;
    }

    public PageResponse<CompanyResponse> list(TenantContext tenant, String q, CompanyStatus status, String industry,
                                               int page, int size, String sort, String direction) {
        Page<Company> result = companies.search(tenant.organizationId(), clean(q), status, clean(industry),
            pageableFactory.create(page, size, sort, direction, SORT_FIELDS));
        return PageResponse.from(result.map(CompanyResponse::from));
    }

    public CompanyResponse get(TenantContext tenant, UUID id) { return CompanyResponse.from(requireCompany(tenant, id)); }

    @Transactional
    public CompanyResponse create(TenantContext tenant, CompanyRequest request) {
        tenantAccess.requireWrite(tenant);
        Company company = new Company(UUID.randomUUID(), tenant.organizationId(), request.name().trim(), clean(request.website()),
            clean(request.industry()), request.companySize(), clean(request.city()), clean(request.state()), clean(request.country()),
            clean(request.description()), request.status());
        return CompanyResponse.from(companies.save(company));
    }

    @Transactional
    public CompanyResponse update(TenantContext tenant, UUID id, CompanyRequest request) {
        tenantAccess.requireWrite(tenant);
        Company company = requireCompany(tenant, id);
        company.update(request.name().trim(), clean(request.website()), clean(request.industry()), request.companySize(),
            clean(request.city()), clean(request.state()), clean(request.country()), clean(request.description()), request.status());
        return CompanyResponse.from(companies.save(company));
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
    private static String clean(String value) { return value == null || value.isBlank() ? null : value.trim(); }
}
