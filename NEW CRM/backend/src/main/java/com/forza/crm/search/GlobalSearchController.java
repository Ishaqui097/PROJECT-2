package com.forza.crm.search;

import java.util.List;
import com.forza.crm.activity.ActivityResponse;
import com.forza.crm.activity.ActivityService;
import com.forza.crm.company.CompanyResponse;
import com.forza.crm.company.CompanyService;
import com.forza.crm.contact.ContactResponse;
import com.forza.crm.contact.ContactService;
import com.forza.crm.deal.DealResponse;
import com.forza.crm.deal.DealService;
import com.forza.crm.lead.LeadResponse;
import com.forza.crm.lead.LeadService;
import com.forza.crm.security.TenantAccessService;
import com.forza.crm.security.TenantContext;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1/search")
public class GlobalSearchController {
    private final ContactService contactService;
    private final CompanyService companyService;
    private final LeadService leadService;
    private final DealService dealService;
    private final ActivityService activityService;
    private final TenantAccessService tenantAccess;

    public GlobalSearchController(
        ContactService contactService,
        CompanyService companyService,
        LeadService leadService,
        DealService dealService,
        ActivityService activityService,
        TenantAccessService tenantAccess
    ) {
        this.contactService = contactService;
        this.companyService = companyService;
        this.leadService = leadService;
        this.dealService = dealService;
        this.activityService = activityService;
        this.tenantAccess = tenantAccess;
    }

    public record GlobalSearchResponse(
        String query,
        List<ContactResponse> contacts,
        List<CompanyResponse> companies,
        List<LeadResponse> leads,
        List<DealResponse> deals,
        List<ActivityResponse> activities
    ) {}

    @GetMapping
    public GlobalSearchResponse search(@AuthenticationPrincipal Jwt jwt, @RequestParam(defaultValue = "") @Size(max = 160) String q) {
        TenantContext tenant = tenantAccess.require(jwt);
        String trimmed = q == null ? "" : q.trim();
        if (trimmed.isEmpty()) {
            return new GlobalSearchResponse("", List.of(), List.of(), List.of(), List.of(), List.of());
        }
        return new GlobalSearchResponse(
            trimmed,
            contactService.list(tenant, trimmed, null, null, 0, 5, "updatedAt", "desc").content(),
            companyService.list(tenant, trimmed, null, null, 0, 5, "name", "asc").content(),
            leadService.list(tenant, trimmed, null, null, null, 0, 5, "updatedAt", "desc").content(),
            dealService.list(tenant, trimmed, null, null, 0, 5, "updatedAt", "desc").content(),
            activityService.list(tenant, trimmed, null, null, null, 0, 5, "updatedAt", "desc").content()
        );
    }
}
