package com.forza.crm.dashboard;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.forza.crm.activity.ActivityRepository;
import com.forza.crm.activity.ActivityResponse;
import com.forza.crm.activity.ActivityService;
import com.forza.crm.activity.ActivityStatus;
import com.forza.crm.company.CompanyService;
import com.forza.crm.contact.ContactService;
import com.forza.crm.deal.DealResponse;
import com.forza.crm.deal.DealService;
import com.forza.crm.deal.DealStage;
import com.forza.crm.lead.LeadService;
import com.forza.crm.security.TenantAccessService;
import com.forza.crm.security.TenantContext;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {
    private final ContactService contactService;
    private final CompanyService companyService;
    private final LeadService leadService;
    private final DealService dealService;
    private final ActivityService activityService;
    private final ActivityRepository activityRepository;
    private final TenantAccessService tenantAccess;

    public DashboardController(
        ContactService contactService,
        CompanyService companyService,
        LeadService leadService,
        DealService dealService,
        ActivityService activityService,
        ActivityRepository activityRepository,
        TenantAccessService tenantAccess
    ) {
        this.contactService = contactService;
        this.companyService = companyService;
        this.leadService = leadService;
        this.dealService = dealService;
        this.activityService = activityService;
        this.activityRepository = activityRepository;
        this.tenantAccess = tenantAccess;
    }

    public record DashboardSummaryResponse(
        long totalContacts,
        long totalCompanies,
        long totalLeads,
        long totalDeals,
        long openDeals,
        long wonDeals,
        BigDecimal openPipelineValue,
        BigDecimal weightedPipelineValue,
        BigDecimal wonRevenue,
        long openActivities,
        long overdueActivities,
        Map<String, Long> dealsByStage,
        List<DealResponse> recentDeals,
        List<ActivityResponse> upcomingActivities
    ) {}

    @GetMapping("/summary")
    public DashboardSummaryResponse summary(@AuthenticationPrincipal Jwt jwt) {
        TenantContext tenant = tenantAccess.require(jwt);
        long totalContacts = contactService.list(tenant, null, null, null, 0, 1, "updatedAt", "desc").totalElements();
        long totalCompanies = companyService.list(tenant, null, null, null, 0, 1, "name", "asc").totalElements();
        long totalLeads = leadService.list(tenant, null, null, null, null, 0, 1, "updatedAt", "desc").totalElements();

        List<DealResponse> allDeals = dealService.listAllForBoard(tenant);
        Map<String, Long> byStage = new LinkedHashMap<>();
        for (DealStage stage : DealStage.values()) {
            byStage.put(stage.name(), 0L);
        }

        long openDeals = 0;
        long wonDeals = 0;
        BigDecimal openValue = BigDecimal.ZERO;
        BigDecimal weightedValue = BigDecimal.ZERO;
        BigDecimal wonRevenue = BigDecimal.ZERO;

        for (DealResponse deal : allDeals) {
            byStage.merge(deal.stage().name(), 1L, Long::sum);
            if (deal.stage() == DealStage.CLOSED_WON) {
                wonDeals++;
                wonRevenue = wonRevenue.add(deal.amount());
            } else if (deal.stage() != DealStage.CLOSED_LOST) {
                openDeals++;
                openValue = openValue.add(deal.amount());
                weightedValue = weightedValue.add(deal.weightedAmount());
            }
        }

        List<ActivityStatus> activeStatuses = List.of(ActivityStatus.OPEN, ActivityStatus.IN_PROGRESS);
        long openActivities = activityRepository.countByOrganizationIdAndStatusIn(tenant.organizationId(), activeStatuses);
        long overdueActivities = activityRepository.countByOrganizationIdAndStatusInAndDueAtBefore(
            tenant.organizationId(), activeStatuses, Instant.now()
        );
        List<ActivityResponse> upcoming = activityService.list(tenant, null, null, null, null, 0, 6, "dueAt", "asc").content();

        return new DashboardSummaryResponse(
            totalContacts,
            totalCompanies,
            totalLeads,
            allDeals.size(),
            openDeals,
            wonDeals,
            openValue,
            weightedValue,
            wonRevenue,
            openActivities,
            overdueActivities,
            byStage,
            allDeals.stream().limit(5).toList(),
            upcoming
        );
    }
}
