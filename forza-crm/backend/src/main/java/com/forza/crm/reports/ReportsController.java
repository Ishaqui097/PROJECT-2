package com.forza.crm.reports;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.forza.crm.activity.ActivityRepository;
import com.forza.crm.activity.ActivityStatus;
import com.forza.crm.company.CompanyResponse;
import com.forza.crm.company.CompanyService;
import com.forza.crm.contact.ContactResponse;
import com.forza.crm.contact.ContactService;
import com.forza.crm.deal.DealResponse;
import com.forza.crm.deal.DealService;
import com.forza.crm.deal.DealStage;
import com.forza.crm.lead.LeadResponse;
import com.forza.crm.lead.LeadService;
import com.forza.crm.lead.LeadStatus;
import com.forza.crm.security.TenantAccessService;
import com.forza.crm.security.TenantContext;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reports")
public class ReportsController {
    private final ContactService contactService;
    private final CompanyService companyService;
    private final LeadService leadService;
    private final DealService dealService;
    private final ActivityRepository activityRepository;
    private final TenantAccessService tenantAccess;

    public ReportsController(
        ContactService contactService,
        CompanyService companyService,
        LeadService leadService,
        DealService dealService,
        ActivityRepository activityRepository,
        TenantAccessService tenantAccess
    ) {
        this.contactService = contactService;
        this.companyService = companyService;
        this.leadService = leadService;
        this.dealService = dealService;
        this.activityRepository = activityRepository;
        this.tenantAccess = tenantAccess;
    }

    public record StageMetric(String stage, long count, BigDecimal totalAmount, BigDecimal weightedAmount) {}

    public record ReportsOverviewResponse(
        long totalContacts,
        long totalCompanies,
        long totalLeads,
        long convertedLeads,
        double leadConversionRate,
        long totalDeals,
        long wonDeals,
        long lostDeals,
        double winRate,
        BigDecimal averageDealSize,
        BigDecimal wonRevenue,
        BigDecimal openPipelineValue,
        BigDecimal weightedForecast,
        long completedActivities,
        Map<String, Long> leadsBySource,
        Map<String, Long> leadsByStatus,
        List<StageMetric> pipelineStages,
        List<DealResponse> atRiskDeals
    ) {}

    @GetMapping("/overview")
    public ReportsOverviewResponse overview(@AuthenticationPrincipal Jwt jwt) {
        TenantContext tenant = tenantAccess.require(jwt);
        long totalContacts = contactService.list(tenant, null, null, null, 0, 1, "updatedAt", "desc").totalElements();
        long totalCompanies = companyService.list(tenant, null, null, null, 0, 1, "name", "asc").totalElements();
        List<LeadResponse> allLeads = leadService.list(tenant, null, null, null, null, 0, 100, "updatedAt", "desc").content();
        List<DealResponse> allDeals = dealService.listAllForBoard(tenant);

        long convertedLeads = allLeads.stream().filter(l -> l.status() == LeadStatus.CONVERTED).count();
        double leadConversionRate = allLeads.isEmpty() ? 0.0 : Math.round((convertedLeads * 1000.0) / allLeads.size()) / 10.0;

        Map<String, Long> bySource = new LinkedHashMap<>();
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (LeadResponse lead : allLeads) {
            String src = lead.source() != null && !lead.source().isBlank() ? lead.source() : "Unspecified";
            bySource.merge(src, 1L, Long::sum);
            byStatus.merge(lead.status().name(), 1L, Long::sum);
        }

        Map<DealStage, List<DealResponse>> grouped = new LinkedHashMap<>();
        for (DealStage s : DealStage.values()) {
            grouped.put(s, new java.util.ArrayList<>());
        }
        long won = 0;
        long lost = 0;
        BigDecimal wonRev = BigDecimal.ZERO;
        BigDecimal openVal = BigDecimal.ZERO;
        BigDecimal weighted = BigDecimal.ZERO;
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (DealResponse d : allDeals) {
            grouped.get(d.stage()).add(d);
            totalAmount = totalAmount.add(d.amount());
            if (d.stage() == DealStage.CLOSED_WON) {
                won++;
                wonRev = wonRev.add(d.amount());
            } else if (d.stage() == DealStage.CLOSED_LOST) {
                lost++;
            } else {
                openVal = openVal.add(d.amount());
                weighted = weighted.add(d.weightedAmount());
            }
        }

        long closed = won + lost;
        double winRate = closed == 0 ? 0.0 : Math.round((won * 1000.0) / closed) / 10.0;
        BigDecimal avgDeal = allDeals.isEmpty() ? BigDecimal.ZERO
            : totalAmount.divide(BigDecimal.valueOf(allDeals.size()), 2, RoundingMode.HALF_UP);

        List<StageMetric> stageMetrics = grouped.entrySet().stream().map(e -> {
            BigDecimal sum = e.getValue().stream().map(DealResponse::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal w = e.getValue().stream().map(DealResponse::weightedAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
            return new StageMetric(e.getKey().name(), e.getValue().size(), sum, w);
        }).toList();

        LocalDate today = LocalDate.now();
        List<DealResponse> atRisk = allDeals.stream()
            .filter(d -> d.stage() != DealStage.CLOSED_WON && d.stage() != DealStage.CLOSED_LOST)
            .filter(d -> d.expectedCloseDate() != null && d.expectedCloseDate().isBefore(today))
            .limit(10)
            .toList();

        long completedActivities = activityRepository.countByOrganizationIdAndStatusIn(
            tenant.organizationId(), List.of(ActivityStatus.COMPLETED)
        );

        return new ReportsOverviewResponse(
            totalContacts,
            totalCompanies,
            allLeads.size(),
            convertedLeads,
            leadConversionRate,
            allDeals.size(),
            won,
            lost,
            winRate,
            avgDeal,
            wonRev,
            openVal,
            weighted,
            completedActivities,
            bySource,
            byStatus,
            stageMetrics,
            atRisk
        );
    }

    @GetMapping("/export/{entity}")
    public ResponseEntity<String> exportCsv(@AuthenticationPrincipal Jwt jwt, @PathVariable String entity) {
        TenantContext tenant = tenantAccess.require(jwt);
        StringBuilder csv = new StringBuilder();
        switch (entity.toLowerCase()) {
            case "contacts" -> {
                csv.append("First Name,Last Name,Email,Phone,Job Title,Company,Status\n");
                for (ContactResponse c : contactService.list(tenant, null, null, null, 0, 100, "lastName", "asc").content()) {
                    csv.append(row(c.firstName(), c.lastName(), c.email(), c.phone(), c.jobTitle(), c.companyName(), c.status().name()));
                }
            }
            case "companies" -> {
                csv.append("Name,Website,Industry,City,Country,Contacts,Status\n");
                for (CompanyResponse co : companyService.list(tenant, null, null, null, 0, 100, "name", "asc").content()) {
                    csv.append(row(co.name(), co.website(), co.industry(), co.city(), co.country(), String.valueOf(co.contactCount()), co.status().name()));
                }
            }
            case "leads" -> {
                csv.append("First Name,Last Name,Email,Phone,Company,Source,Score,Priority,Status\n");
                for (LeadResponse l : leadService.list(tenant, null, null, null, null, 0, 100, "updatedAt", "desc").content()) {
                    csv.append(row(l.firstName(), l.lastName(), l.email(), l.phone(), l.companyName(), l.source(), String.valueOf(l.score()), l.priority().name(), l.status().name()));
                }
            }
            case "deals" -> {
                csv.append("Title,Pipeline,Stage,Amount,Currency,Probability,Expected Close,Company\n");
                for (DealResponse d : dealService.listAllForBoard(tenant)) {
                    csv.append(row(d.title(), d.pipelineName(), d.stage().name(), d.amount().toPlainString(), d.currency(), String.valueOf(d.probability()), d.expectedCloseDate() != null ? d.expectedCloseDate().toString() : "", d.companyName()));
                }
            }
            default -> throw new IllegalArgumentException("Unsupported export entity: " + entity);
        }

        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"forza-" + entity.toLowerCase() + ".csv\"")
            .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
            .body(csv.toString());
    }

    private static String row(String... cols) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cols.length; i++) {
            if (i > 0) sb.append(',');
            String val = cols[i] == null ? "" : cols[i].replace("\"", "\"\"");
            sb.append('"').append(val).append('"');
        }
        return sb.append('\n').toString();
    }
}
