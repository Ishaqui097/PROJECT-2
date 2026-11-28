package com.forza.crm.ai;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import com.forza.crm.activity.ActivityResponse;
import com.forza.crm.activity.ActivityService;
import com.forza.crm.ai.AiDtos.AiActionRequest;
import com.forza.crm.ai.AiDtos.AiCreatedRecord;
import com.forza.crm.common.PageResponse;
import com.forza.crm.company.CompanyResponse;
import com.forza.crm.company.CompanyService;
import com.forza.crm.contact.ContactRequest;
import com.forza.crm.contact.ContactResponse;
import com.forza.crm.contact.ContactService;
import com.forza.crm.contact.ContactStatus;
import com.forza.crm.deal.DealResponse;
import com.forza.crm.deal.DealService;
import com.forza.crm.lead.LeadPriority;
import com.forza.crm.lead.LeadRequest;
import com.forza.crm.lead.LeadResponse;
import com.forza.crm.lead.LeadService;
import com.forza.crm.lead.LeadStatus;
import com.forza.crm.marketing.MarketingBrandProfile;
import com.forza.crm.marketing.MarketingBrandProfileRepository;
import com.forza.crm.marketing.MarketingCampaignRepository;
import com.forza.crm.security.TenantContext;
import org.springframework.stereotype.Service;

@Service
public class AiCrmToolsService {
    private final ContactService contactService;
    private final CompanyService companyService;
    private final LeadService leadService;
    private final DealService dealService;
    private final ActivityService activityService;
    private final MarketingBrandProfileRepository brandProfiles;
    private final MarketingCampaignRepository marketingCampaigns;

    public AiCrmToolsService(
        ContactService contactService,
        CompanyService companyService,
        LeadService leadService,
        DealService dealService,
        ActivityService activityService,
        MarketingBrandProfileRepository brandProfiles,
        MarketingCampaignRepository marketingCampaigns
    ) {
        this.contactService = contactService;
        this.companyService = companyService;
        this.leadService = leadService;
        this.dealService = dealService;
        this.activityService = activityService;
        this.brandProfiles = brandProfiles;
        this.marketingCampaigns = marketingCampaigns;
    }

    public record CrmContextSnapshot(
        String summaryText,
        List<String> toolsUsed,
        long totalContacts,
        long totalCompanies,
        long totalLeads
    ) {}

    public CrmContextSnapshot gatherContext(TenantContext tenant, String query, String contextType, UUID contextId) {
        List<String> tools = new ArrayList<>();
        StringBuilder sb = new StringBuilder();

        PageResponse<ContactResponse> contacts = contactService.list(tenant, null, null, null, 0, 5, "updatedAt", "desc");
        tools.add("list_contacts");
        PageResponse<CompanyResponse> companies = companyService.list(tenant, null, null, null, 0, 5, "name", "asc");
        tools.add("list_companies");
        PageResponse<LeadResponse> leads = leadService.list(tenant, null, null, null, null, 0, 5, "updatedAt", "desc");
        tools.add("list_leads");
        PageResponse<DealResponse> deals = dealService.list(tenant, null, null, null, 0, 5, "updatedAt", "desc");
        tools.add("list_deals");
        PageResponse<ActivityResponse> activities = activityService.list(tenant, null, null, null, null, 0, 5, "dueAt", "asc");
        tools.add("list_activities");

        sb.append("Workspace Totals: ")
            .append(contacts.totalElements()).append(" contacts, ")
            .append(companies.totalElements()).append(" companies, ")
            .append(leads.totalElements()).append(" leads, ")
            .append(deals.totalElements()).append(" deals, ")
            .append(activities.totalElements()).append(" activities, ")
            .append(marketingCampaigns.findByOrganizationIdOrderByUpdatedAtDesc(tenant.organizationId()).size()).append(" marketing campaigns.\n\n");

        brandProfiles.findFirstByOrganizationIdOrderByUpdatedAtDesc(tenant.organizationId()).ifPresent(brand -> {
            tools.add("get_brand_profile");
            sb.append("Brand Identity (").append(brand.getBrandName()).append("): Tone=").append(brand.getToneOfVoice());
            if (brand.getTargetAudience() != null && !brand.getTargetAudience().isBlank()) {
                sb.append("; Audience=").append(brand.getTargetAudience());
            }
            if (brand.getForbiddenTerms() != null && !brand.getForbiddenTerms().isBlank()) {
                sb.append("; Avoid terms=").append(brand.getForbiddenTerms());
            }
            sb.append(".\n\n");
        });

        if (contextId != null && contextType != null) {
            appendFocusedRecord(tenant, contextType, contextId, sb, tools);
        }

        if (query != null && !query.isBlank() && query.trim().length() <= 80) {
            String q = extractSearchKeyword(query);
            if (!q.isBlank()) {
                PageResponse<ContactResponse> matchedContacts = contactService.list(tenant, q, null, null, 0, 5, "updatedAt", "desc");
                PageResponse<CompanyResponse> matchedCompanies = companyService.list(tenant, q, null, null, 0, 5, "name", "asc");
                PageResponse<LeadResponse> matchedLeads = leadService.list(tenant, q, null, null, null, 0, 5, "updatedAt", "desc");
                if (matchedContacts.totalElements() > 0 || matchedCompanies.totalElements() > 0 || matchedLeads.totalElements() > 0) {
                    tools.add("search_crm");
                    sb.append("Search Matches for \"").append(q).append("\":\n");
                    matchedContacts.content().forEach(c -> sb.append("- Contact: ").append(c.fullName())
                        .append(c.companyName() != null ? " (" + c.companyName() + ")" : "")
                        .append(c.email() != null ? " <" + c.email() + ">" : "").append("\n"));
                    matchedCompanies.content().forEach(co -> sb.append("- Company: ").append(co.name())
                        .append(co.industry() != null ? " [" + co.industry() + "]" : "")
                        .append(" (").append(co.contactCount()).append(" contacts)\n"));
                    matchedLeads.content().forEach(l -> sb.append("- Lead: ").append(l.fullName())
                        .append(" [").append(l.status()).append(", ").append(l.priority()).append(", score ").append(l.score()).append("]\n"));
                    sb.append("\n");
                }
            }
        }

        if (!leads.content().isEmpty()) {
            sb.append("Recent Leads:\n");
            leads.content().forEach(l -> sb.append("- ").append(l.fullName())
                .append(l.companyName() != null ? " @ " + l.companyName() : "")
                .append(" | Status: ").append(l.status())
                .append(" | Priority: ").append(l.priority())
                .append(" | Score: ").append(l.score()).append("\n"));
            sb.append("\n");
        }

        if (!contacts.content().isEmpty()) {
            sb.append("Recent Contacts:\n");
            contacts.content().forEach(c -> sb.append("- ").append(c.fullName())
                .append(c.companyName() != null ? " @ " + c.companyName() : " (No company)")
                .append(c.email() != null ? " | " + c.email() : "").append("\n"));
            sb.append("\n");
        }

        if (!companies.content().isEmpty()) {
            sb.append("Companies:\n");
            companies.content().forEach(co -> sb.append("- ").append(co.name())
                .append(co.industry() != null ? " | " + co.industry() : "")
                .append(" | Contacts: ").append(co.contactCount()).append("\n"));
        }

        return new CrmContextSnapshot(sb.toString().trim(), tools, contacts.totalElements(), companies.totalElements(), leads.totalElements());
    }

    public AiCreatedRecord executeAction(TenantContext tenant, AiActionRequest action) {
        if (action == null || action.type() == null) return null;
        return switch (action.type()) {
            case "CREATE_LEAD" -> {
                LeadResponse created = leadService.create(tenant, new LeadRequest(
                    action.firstName(),
                    action.lastName(),
                    action.email(),
                    action.phone(),
                    null,
                    null,
                    action.companyName(),
                    action.source() != null ? action.source() : "AI Assistant",
                    LeadStatus.NEW,
                    LeadPriority.MEDIUM,
                    null,
                    "Created via FORZA AI Assistant",
                    tenant.subject()
                ));
                yield new AiCreatedRecord("lead", created.id(), created.fullName(), "/leads/" + created.id());
            }
            case "CREATE_CONTACT" -> {
                ContactResponse created = contactService.create(tenant, new ContactRequest(
                    action.firstName(),
                    action.lastName(),
                    action.email(),
                    action.phone(),
                    null,
                    action.source() != null ? action.source() : "AI Assistant",
                    ContactStatus.ACTIVE,
                    "Created via FORZA AI Assistant",
                    null,
                    tenant.subject()
                ));
                yield new AiCreatedRecord("contact", created.id(), created.fullName(), "/contacts/" + created.id());
            }
            default -> throw new IllegalArgumentException("Unsupported AI action: " + action.type());
        };
    }

    private void appendFocusedRecord(TenantContext tenant, String contextType, UUID contextId, StringBuilder sb, List<String> tools) {
        try {
            switch (contextType.toLowerCase()) {
                case "contact" -> {
                    ContactResponse c = contactService.get(tenant, contextId);
                    tools.add("get_contact");
                    sb.append("Focused Contact: ").append(c.fullName())
                        .append(" | Email: ").append(c.email())
                        .append(" | Phone: ").append(c.phone())
                        .append(" | Company: ").append(c.companyName())
                        .append(" | Notes: ").append(c.notes()).append("\n\n");
                }
                case "company" -> {
                    CompanyResponse co = companyService.get(tenant, contextId);
                    tools.add("get_company");
                    sb.append("Focused Company: ").append(co.name())
                        .append(" | Industry: ").append(co.industry())
                        .append(" | Contacts: ").append(co.contactCount())
                        .append(" | Description: ").append(co.description()).append("\n\n");
                }
                case "lead" -> {
                    LeadResponse l = leadService.get(tenant, contextId);
                    tools.add("get_lead");
                    sb.append("Focused Lead: ").append(l.fullName())
                        .append(" | Status: ").append(l.status())
                        .append(" | Priority: ").append(l.priority())
                        .append(" | Score: ").append(l.score())
                        .append(" | Notes: ").append(l.notes()).append("\n\n");
                }
                default -> {}
            }
        } catch (Exception ignored) {
            // Do not leak missing/cross-tenant record existence.
        }
    }

    private static String extractSearchKeyword(String prompt) {
        String[] words = prompt.replaceAll("[^A-Za-z0-9@.\\s-]", " ").trim().split("\\s+");
        for (int i = words.length - 1; i >= 0; i--) {
            String w = words[i];
            if (w.length() >= 3 && !SetWords.STOPWORDS.contains(w.toLowerCase())) {
                return w;
            }
        }
        return "";
    }

    private static final class SetWords {
        private static final java.util.Set<String> STOPWORDS = java.util.Set.of(
            "the", "and", "for", "with", "about", "find", "search", "show", "list", "summarize",
            "summary", "what", "who", "how", "are", "our", "all", "crm", "contacts", "companies", "leads"
        );
    }
}
