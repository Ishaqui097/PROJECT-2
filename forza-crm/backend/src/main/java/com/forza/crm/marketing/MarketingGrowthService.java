package com.forza.crm.marketing;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import com.forza.crm.activity.Activity;
import com.forza.crm.activity.ActivityPriority;
import com.forza.crm.activity.ActivityRepository;
import com.forza.crm.activity.ActivityStatus;
import com.forza.crm.activity.ActivityType;
import com.forza.crm.company.Company;
import com.forza.crm.company.CompanyRepository;
import com.forza.crm.lead.Lead;
import com.forza.crm.lead.LeadPriority;
import com.forza.crm.lead.LeadRepository;
import com.forza.crm.lead.LeadStatus;
import com.forza.crm.marketing.MarketingDtos.AccountIntentSummary;
import com.forza.crm.marketing.MarketingDtos.AeoTopicRequest;
import com.forza.crm.marketing.MarketingDtos.BuyerIntentRequest;
import com.forza.crm.marketing.MarketingDtos.CtaRequest;
import com.forza.crm.marketing.MarketingDtos.CtaSubmitRequest;
import com.forza.crm.marketing.MarketingDtos.CtaSubmitResponse;
import com.forza.crm.marketing.MarketingDtos.EventRegistrationRequest;
import com.forza.crm.marketing.MarketingDtos.EventRequest;
import com.forza.crm.marketing.MarketingDtos.LeadScoreRecalcResponse;
import com.forza.crm.marketing.MarketingDtos.LeadScoringRuleRequest;
import com.forza.crm.marketing.MarketingDtos.SeoItemRequest;
import com.forza.crm.security.TenantContext;
import com.forza.crm.workflow.WorkflowEngineService;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class MarketingGrowthService {
    private final MarketingAeoTopicRepository aeoTopics;
    private final MarketingSeoItemRepository seoItems;
    private final MarketingEventRepository events;
    private final MarketingEventRegistrationRepository eventRegistrations;
    private final MarketingCtaRepository ctas;
    private final MarketingBuyerIntentSignalRepository intentSignals;
    private final MarketingLeadScoringRuleRepository scoringRules;
    private final MarketingLeadScoreHistoryRepository scoreHistory;
    private final MarketingCampaignMemberRepository campaignMembers;
    private final MarketingConsentPreferenceRepository consents;
    private final MarketingBrandProfileRepository brandProfiles;
    private final LeadRepository leads;
    private final CompanyRepository companies;
    private final ActivityRepository activities;
    private final WorkflowEngineService workflowEngine;

    public MarketingGrowthService(
        MarketingAeoTopicRepository aeoTopics,
        MarketingSeoItemRepository seoItems,
        MarketingEventRepository events,
        MarketingEventRegistrationRepository eventRegistrations,
        MarketingCtaRepository ctas,
        MarketingBuyerIntentSignalRepository intentSignals,
        MarketingLeadScoringRuleRepository scoringRules,
        MarketingLeadScoreHistoryRepository scoreHistory,
        MarketingCampaignMemberRepository campaignMembers,
        MarketingConsentPreferenceRepository consents,
        MarketingBrandProfileRepository brandProfiles,
        LeadRepository leads,
        CompanyRepository companies,
        ActivityRepository activities,
        WorkflowEngineService workflowEngine
    ) {
        this.aeoTopics = aeoTopics;
        this.seoItems = seoItems;
        this.events = events;
        this.eventRegistrations = eventRegistrations;
        this.ctas = ctas;
        this.intentSignals = intentSignals;
        this.scoringRules = scoringRules;
        this.scoreHistory = scoreHistory;
        this.campaignMembers = campaignMembers;
        this.consents = consents;
        this.brandProfiles = brandProfiles;
        this.leads = leads;
        this.companies = companies;
        this.activities = activities;
        this.workflowEngine = workflowEngine;
    }

    // --- AEO ---
    @Transactional(readOnly = true)
    public List<MarketingAeoTopic> listAeoTopics(TenantContext tenant) {
        return aeoTopics.findByOrganizationIdOrderByUpdatedAtDesc(tenant.organizationId());
    }

    @Transactional
    public MarketingAeoTopic createAeoTopic(TenantContext tenant, AeoTopicRequest req) {
        if (req.topicPrompt() == null || req.topicPrompt().isBlank() || req.targetBrand() == null || req.targetBrand().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Topic prompt and target brand are required.");
        }
        MarketingAeoTopic topic = new MarketingAeoTopic(
            UUID.randomUUID(), tenant.organizationId(), req.campaignId(),
            req.topicPrompt().trim(), req.targetBrand().trim(), req.competitors(), req.targetUrl(),
            "TRACKED", null, buildAeoRecommendations(tenant.organizationId(), req.topicPrompt(), req.targetBrand(), req.targetUrl()), Instant.now()
        );
        return aeoTopics.save(topic);
    }

    @Transactional
    public MarketingAeoTopic analyzeAeoTopic(TenantContext tenant, UUID id) {
        MarketingAeoTopic topic = aeoTopics.findByIdAndOrganizationId(id, tenant.organizationId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "AEO topic not found."));
        String recs = buildAeoRecommendations(tenant.organizationId(), topic.getTopicPrompt(), topic.getTargetBrand(), topic.getTargetUrl());
        topic.recordAnalysis(topic.getTargetUrl() != null && !topic.getTargetUrl().isBlank() ? "NEEDS_OPTIMIZATION" : "TRACKED", topic.getCitationScore(), recs);
        return aeoTopics.save(topic);
    }

    @Transactional
    public void deleteAeoTopic(TenantContext tenant, UUID id) {
        MarketingAeoTopic topic = aeoTopics.findByIdAndOrganizationId(id, tenant.organizationId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "AEO topic not found."));
        aeoTopics.delete(topic);
    }

    private String buildAeoRecommendations(UUID orgId, String prompt, String brand, String url) {
        Optional<MarketingBrandProfile> brandOpt = brandProfiles.findFirstByOrganizationIdOrderByUpdatedAtDesc(orgId);
        List<String> recs = new ArrayList<>();
        if (url == null || url.isBlank()) {
            recs.add("Link a canonical answer page URL so AI engines can cite an authoritative source for \"" + brand + "\".");
        }
        recs.add("Add a concise 40–60 word direct-answer summary at the top of the page targeting: \"" + prompt + "\".");
        recs.add("Include FAQPage and Organization JSON-LD schema markup referencing " + brand + ".");
        if (brandOpt.isPresent() && brandOpt.get().getApprovedClaims() != null && !brandOpt.get().getApprovedClaims().isBlank()) {
            recs.add("Reinforce verifiable brand proof points: " + brandOpt.get().getApprovedClaims());
        }
        recs.add("Note: Live external AI answer citation percentages require connecting an external AEO monitor API.");
        return String.join("\n", recs);
    }

    // --- SEO ---
    @Transactional(readOnly = true)
    public List<MarketingSeoItem> listSeoItems(TenantContext tenant) {
        return seoItems.findByOrganizationIdOrderByUpdatedAtDesc(tenant.organizationId());
    }

    @Transactional
    public MarketingSeoItem createSeoItem(TenantContext tenant, SeoItemRequest req) {
        if (req.keywordOrUrl() == null || req.keywordOrUrl().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Keyword or URL is required.");
        }
        int score = 0;
        List<String> recs = new ArrayList<>();
        String kw = req.targetKeyword() != null && !req.targetKeyword().isBlank() ? req.targetKeyword().trim() : req.keywordOrUrl().trim();
        String title = req.pageTitle() != null ? req.pageTitle().trim() : "";
        String meta = req.metaDescription() != null ? req.metaDescription().trim() : "";

        if (!title.isBlank()) {
            score += (title.length() >= 30 && title.length() <= 60) ? 30 : 15;
            if (title.length() < 30 || title.length() > 60) recs.add("Adjust page title length to 30–60 characters (currently " + title.length() + ").");
            if (title.toLowerCase(Locale.ROOT).contains(kw.toLowerCase(Locale.ROOT))) {
                score += 20;
            } else {
                recs.add("Include target keyword \"" + kw + "\" in the page title.");
            }
        } else {
            recs.add("Add a target page title (30–60 characters).");
        }

        if (!meta.isBlank()) {
            score += (meta.length() >= 120 && meta.length() <= 160) ? 30 : 15;
            if (meta.length() < 120 || meta.length() > 160) recs.add("Adjust meta description to 120–160 characters (currently " + meta.length() + ").");
            if (meta.toLowerCase(Locale.ROOT).contains(kw.toLowerCase(Locale.ROOT))) {
                score += 20;
            } else {
                recs.add("Include target keyword \"" + kw + "\" in the meta description.");
            }
        } else {
            recs.add("Add a compelling meta description (120–160 characters).");
        }

        if (recs.isEmpty()) {
            recs.add("On-page metadata checks passed. Connect Google Search Console for live SERP impressions and clicks.");
        }

        return seoItems.save(new MarketingSeoItem(
            UUID.randomUUID(), tenant.organizationId(), req.campaignId(),
            req.itemType() != null ? req.itemType().trim().toUpperCase(Locale.ROOT) : "KEYWORD",
            req.keywordOrUrl().trim(),
            title.isBlank() ? null : title,
            meta.isBlank() ? null : meta,
            kw,
            req.intentType() != null ? req.intentType().trim().toUpperCase(Locale.ROOT) : "COMMERCIAL",
            req.searchVolumeEst(),
            req.difficultyEst(),
            score,
            String.join("\n", recs),
            req.status() != null ? req.status().trim().toUpperCase(Locale.ROOT) : "PLANNED"
        ));
    }

    @Transactional
    public void deleteSeoItem(TenantContext tenant, UUID id) {
        MarketingSeoItem item = seoItems.findByIdAndOrganizationId(id, tenant.organizationId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "SEO item not found."));
        seoItems.delete(item);
    }

    // --- EVENTS ---
    @Transactional(readOnly = true)
    public List<MarketingEvent> listEvents(TenantContext tenant) {
        return events.findByOrganizationIdOrderByStartsAtAsc(tenant.organizationId());
    }

    @Transactional
    public MarketingEvent createEvent(TenantContext tenant, EventRequest req) {
        if (req.title() == null || req.title().isBlank() || req.startsAt() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Event title and start date/time are required.");
        }
        return events.save(new MarketingEvent(
            UUID.randomUUID(), tenant.organizationId(), req.campaignId(), req.title().trim(),
            req.eventType() != null ? req.eventType().trim().toUpperCase(Locale.ROOT) : "WEBINAR",
            req.status() != null ? req.status().trim().toUpperCase(Locale.ROOT) : "REGISTRATION_OPEN",
            req.startsAt(), req.endsAt(), req.locationOrUrl(), req.capacity(), tenant.subject(), req.description()
        ));
    }

    @Transactional(readOnly = true)
    public List<MarketingEventRegistration> listEventRegistrations(TenantContext tenant, UUID eventId) {
        return eventRegistrations.findByOrganizationIdAndEventIdOrderByCreatedAtDesc(tenant.organizationId(), eventId);
    }

    @Transactional
    public MarketingEventRegistration registerAttendee(TenantContext tenant, UUID eventId, EventRegistrationRequest req) {
        MarketingEvent event = events.findByIdAndOrganizationId(eventId, tenant.organizationId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found."));
        if (req.attendeeName() == null || req.attendeeName().isBlank() || req.attendeeEmail() == null || req.attendeeEmail().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Attendee name and email are required.");
        }
        String email = req.attendeeEmail().trim();
        Optional<Lead> existingLead = leads.findFirstByOrganizationIdAndEmailIgnoreCase(tenant.organizationId(), email);
        UUID leadId = existingLead.map(Lead::getId).orElse(null);

        MarketingEventRegistration reg = eventRegistrations.save(new MarketingEventRegistration(
            UUID.randomUUID(), tenant.organizationId(), eventId, null, leadId,
            req.attendeeName().trim(), email, req.companyName(),
            req.status() != null ? req.status().trim().toUpperCase(Locale.ROOT) : "REGISTERED"
        ));
        if (event.getCampaignId() != null && leadId != null) {
            campaignMembers.save(new MarketingCampaignMember(
                UUID.randomUUID(), tenant.organizationId(), event.getCampaignId(), leadId, null, null, null,
                "EVENT_REGISTERED", BigDecimal.ONE
            ));
        }
        return reg;
    }

    @Transactional
    public MarketingEventRegistration syncRegistrationToCrm(TenantContext tenant, UUID registrationId, String status) {
        MarketingEventRegistration reg = eventRegistrations.findByIdAndOrganizationId(registrationId, tenant.organizationId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Registration not found."));
        if (status != null && !status.isBlank()) {
            reg.setStatus(status.trim().toUpperCase(Locale.ROOT));
        }
        UUID leadId = reg.getLeadId();
        if (leadId == null) {
            Optional<Lead> existing = leads.findFirstByOrganizationIdAndEmailIgnoreCase(tenant.organizationId(), reg.getAttendeeEmail());
            if (existing.isPresent()) {
                leadId = existing.get().getId();
            } else {
                String[] parts = reg.getAttendeeName().trim().split("\\s+", 2);
                String first = parts.length > 0 ? parts[0] : "Event";
                String last = parts.length > 1 ? parts[1] : "Attendee";
                Lead created = leads.save(new Lead(
                    UUID.randomUUID(), tenant.organizationId(), null, first, last, reg.getAttendeeEmail(),
                    null, null, reg.getCompanyName(), "Event Registration",
                    LeadStatus.NEW, LeadPriority.MEDIUM, 45, "Synced from Marketing Event", tenant.subject()
                ));
                leadId = created.getId();
            }
            reg.setLeadId(leadId);
        }
        if (!reg.isFollowupTaskCreated()) {
            activities.save(new Activity(
                UUID.randomUUID(), tenant.organizationId(), ActivityType.FOLLOW_UP,
                "Event follow-up: " + reg.getAttendeeName(),
                "Follow up with event registrant (" + reg.getAttendeeEmail() + ") status: " + reg.getStatus(),
                ActivityStatus.OPEN, ActivityPriority.MEDIUM,
                Instant.now().plus(1, ChronoUnit.DAYS), tenant.subject(),
                null, null, leadId, null
            ));
            reg.setFollowupTaskCreated(true);
        }
        return eventRegistrations.save(reg);
    }

    // --- CTAs ---
    @Transactional(readOnly = true)
    public List<MarketingCta> listCtas(TenantContext tenant) {
        return ctas.findByOrganizationIdOrderByUpdatedAtDesc(tenant.organizationId());
    }

    @Transactional
    public MarketingCta createCta(TenantContext tenant, CtaRequest req) {
        if (req.name() == null || req.name().isBlank() || req.buttonText() == null || req.buttonText().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "CTA name and button text are required.");
        }
        String slug = req.embedSlug() != null && !req.embedSlug().isBlank()
            ? req.embedSlug().trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9-]+", "-")
            : req.name().trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-") + "-" + UUID.randomUUID().toString().substring(0, 6);
        return ctas.save(new MarketingCta(
            UUID.randomUUID(), tenant.organizationId(), req.campaignId(), req.name().trim(),
            req.ctaType() != null ? req.ctaType().trim().toUpperCase(Locale.ROOT) : "INLINE_FORM",
            req.headline(), req.buttonText().trim(), req.destinationUrl(), slug,
            req.captureFieldsJson() != null && !req.captureFieldsJson().isBlank() ? req.captureFieldsJson() : "[\"firstName\",\"lastName\",\"email\",\"companyName\"]",
            req.status() != null ? req.status().trim().toUpperCase(Locale.ROOT) : "ACTIVE"
        ));
    }

    @Transactional
    public CtaSubmitResponse submitCta(UUID orgId, String slug, CtaSubmitRequest req, String actorSubject) {
        MarketingCta cta = ctas.findByOrganizationIdAndEmbedSlug(orgId, slug)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "CTA not found."));
        if (req.email() == null || req.email().isBlank() || !req.email().contains("@")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A valid email address is required.");
        }
        cta.incrementClick();
        cta.incrementSubmission();
        ctas.save(cta);

        String email = req.email().trim();
        Optional<Lead> existing = leads.findFirstByOrganizationIdAndEmailIgnoreCase(orgId, email);
        boolean duplicate = existing.isPresent();
        Lead lead;
        if (duplicate) {
            lead = existing.get();
        } else {
            String first = req.firstName() != null && !req.firstName().isBlank() ? req.firstName().trim() : "Prospect";
            String last = req.lastName() != null && !req.lastName().isBlank() ? req.lastName().trim() : "Lead";
            lead = leads.save(new Lead(
                UUID.randomUUID(), orgId, null, first, last, email,
                req.phone(), req.jobTitle(), req.companyName(),
                "CTA: " + cta.getName(), LeadStatus.NEW, LeadPriority.HIGH, 55,
                "Captured via CTA (" + cta.getEmbedSlug() + ")", actorSubject
            ));
        }

        if (Boolean.FALSE.equals(req.marketingConsent())) {
            consents.save(new MarketingConsentPreference(
                UUID.randomUUID(), orgId, email, req.phone(), null, lead.getId(),
                false, false, false, null, "CTA Form"
            ));
        }

        if (cta.getCampaignId() != null) {
            campaignMembers.save(new MarketingCampaignMember(
                UUID.randomUUID(), orgId, cta.getCampaignId(), lead.getId(), null, null, null,
                "CONVERSION", BigDecimal.ONE
            ));
        }

        intentSignals.save(new MarketingBuyerIntentSignal(
            UUID.randomUUID(), orgId, lead.getCompany() != null ? lead.getCompany().getId() : null,
            null, lead.getId(), cta.getCampaignId(),
            "CTA_SUBMISSION", cta.getName(), "HIGH_INTENT", 78,
            "Submitted CTA \"" + cta.getName() + "\" (" + email + ")", Instant.now()
        ));

        workflowEngine.fireTrigger(
            orgId, actorSubject != null ? actorSubject : "system",
            "CTA_SUBMITTED", cta.getEmbedSlug(), "LEAD", lead.getId(),
            lead.getFirstName() + " " + lead.getLastName(), "/leads/" + lead.getId()
        );

        return new CtaSubmitResponse(
            duplicate, lead.getId(), cta.getCampaignId(),
            duplicate ? "Existing lead matched and conversion attributed." : "New CRM lead created and conversion attributed."
        );
    }

    @Transactional
    public void deleteCta(TenantContext tenant, UUID id) {
        MarketingCta cta = ctas.findByIdAndOrganizationId(id, tenant.organizationId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "CTA not found."));
        ctas.delete(cta);
    }

    // --- BUYER INTENT ---
    @Transactional(readOnly = true)
    public List<MarketingBuyerIntentSignal> listIntentSignals(TenantContext tenant) {
        return intentSignals.findByOrganizationIdOrderByOccurredAtDesc(tenant.organizationId());
    }

    @Transactional(readOnly = true)
    public List<AccountIntentSummary> listAccountIntentSummaries(TenantContext tenant) {
        UUID orgId = tenant.organizationId();
        List<MarketingBuyerIntentSignal> signals = intentSignals.findByOrganizationIdOrderByOccurredAtDesc(orgId);
        Map<UUID, Company> companyMap = new LinkedHashMap<>();
        for (Company co : companies.search(orgId, null, null, null, PageRequest.of(0, 500)).getContent()) {
            companyMap.put(co.getId(), co);
        }

        Map<UUID, List<MarketingBuyerIntentSignal>> byCompany = new LinkedHashMap<>();
        for (MarketingBuyerIntentSignal s : signals) {
            if (s.getCompanyId() != null) {
                byCompany.computeIfAbsent(s.getCompanyId(), k -> new ArrayList<>()).add(s);
            }
        }
        List<AccountIntentSummary> out = new ArrayList<>();
        for (Map.Entry<UUID, List<MarketingBuyerIntentSignal>> entry : byCompany.entrySet()) {
            Company co = companyMap.get(entry.getKey());
            if (co == null) continue;
            List<MarketingBuyerIntentSignal> list = entry.getValue();
            int max = list.stream().mapToInt(MarketingBuyerIntentSignal::getStrengthScore).max().orElse(0);
            int avg = (int) Math.round(list.stream().mapToInt(MarketingBuyerIntentSignal::getStrengthScore).average().orElse(0));
            out.add(new AccountIntentSummary(
                co.getId(), co.getName(), co.getIndustry(), list.size(), max, avg,
                list.get(0).getCategory(), list.get(0).getOccurredAt()
            ));
        }
        out.sort((a, b) -> Integer.compare(b.maxStrength(), a.maxStrength()));
        return out;
    }

    @Transactional
    public MarketingBuyerIntentSignal recordIntentSignal(TenantContext tenant, BuyerIntentRequest req) {
        if (req.summary() == null || req.summary().isBlank() || req.signalType() == null || req.signalType().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Signal type and summary are required.");
        }
        int score = req.strengthScore() != null ? Math.max(1, Math.min(100, req.strengthScore())) : 60;
        return intentSignals.save(new MarketingBuyerIntentSignal(
            UUID.randomUUID(), tenant.organizationId(), req.companyId(), req.contactId(), req.leadId(), req.campaignId(),
            req.signalType().trim().toUpperCase(Locale.ROOT),
            req.signalSource() != null && !req.signalSource().isBlank() ? req.signalSource().trim() : "CRM Signal",
            req.category() != null ? req.category().trim().toUpperCase(Locale.ROOT) : (score >= 70 ? "HIGH_INTENT" : "EVALUATION"),
            score, req.summary().trim(), Instant.now()
        ));
    }

    @Transactional
    public Activity createIntentFollowupTask(TenantContext tenant, UUID companyId, UUID leadId, String summary) {
        return activities.save(new Activity(
            UUID.randomUUID(), tenant.organizationId(), ActivityType.FOLLOW_UP,
            "High-intent outreach: " + (summary != null ? summary : "Account intent detected"),
            "Triggered from Marketing Buyer Intent workspace.",
            ActivityStatus.OPEN, ActivityPriority.HIGH,
            Instant.now().plus(1, ChronoUnit.DAYS), tenant.subject(),
            null, companyId, leadId, null
        ));
    }

    // --- LEAD SCORING ---
    @Transactional(readOnly = true)
    public List<MarketingLeadScoringRule> listScoringRules(TenantContext tenant) {
        return scoringRules.findByOrganizationIdOrderByCreatedAtAsc(tenant.organizationId());
    }

    @Transactional(readOnly = true)
    public List<MarketingLeadScoreHistory> listScoreHistory(TenantContext tenant) {
        return scoreHistory.findTop50ByOrganizationIdOrderByCreatedAtDesc(tenant.organizationId());
    }

    @Transactional
    public MarketingLeadScoringRule createScoringRule(TenantContext tenant, LeadScoringRuleRequest req) {
        if (req.name() == null || req.name().isBlank() || req.conditionField() == null || req.points() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rule name, condition field, and points are required.");
        }
        return scoringRules.save(new MarketingLeadScoringRule(
            UUID.randomUUID(), tenant.organizationId(), req.name().trim(),
            req.category() != null ? req.category().trim().toUpperCase(Locale.ROOT) : "DEMOGRAPHIC",
            req.conditionField().trim().toUpperCase(Locale.ROOT),
            req.operator() != null ? req.operator().trim().toUpperCase(Locale.ROOT) : "EXISTS",
            req.conditionValue(), req.points(), req.active() == null || req.active()
        ));
    }

    @Transactional
    public MarketingLeadScoringRule toggleScoringRule(TenantContext tenant, UUID id) {
        MarketingLeadScoringRule rule = scoringRules.findByIdAndOrganizationId(id, tenant.organizationId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Scoring rule not found."));
        rule.setActive(!rule.isActive());
        return scoringRules.save(rule);
    }

    @Transactional
    public void deleteScoringRule(TenantContext tenant, UUID id) {
        MarketingLeadScoringRule rule = scoringRules.findByIdAndOrganizationId(id, tenant.organizationId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Scoring rule not found."));
        scoringRules.delete(rule);
    }

    @Transactional
    public LeadScoreRecalcResponse recalculateLeadScores(TenantContext tenant) {
        UUID orgId = tenant.organizationId();
        List<MarketingLeadScoringRule> activeRules = scoringRules.findByOrganizationIdAndActiveTrue(orgId);
        List<Lead> orgLeads = leads.search(orgId, null, null, null, null, PageRequest.of(0, 500)).getContent();
        List<MarketingBuyerIntentSignal> allSignals = intentSignals.findByOrganizationIdOrderByOccurredAtDesc(orgId);
        List<MarketingCampaignMember> allMembers = campaignMembers.findByOrganizationIdOrderByCreatedAtDesc(orgId);

        int updated = 0;
        for (Lead lead : orgLeads) {
            int previous = lead.getScore();
            int computed = 15; // baseline
            List<String> reasons = new ArrayList<>();
            reasons.add("Baseline (+15)");

            long signalCount = allSignals.stream().filter(s -> lead.getId().equals(s.getLeadId())).count();
            long touchCount = allMembers.stream().filter(m -> lead.getId().equals(m.getLeadId())).count();

            for (MarketingLeadScoringRule rule : activeRules) {
                if (matchesRule(lead, signalCount, touchCount, rule)) {
                    computed += rule.getPoints();
                    reasons.add(rule.getName() + " (" + (rule.getPoints() >= 0 ? "+" : "") + rule.getPoints() + ")");
                }
            }
            if (activeRules.isEmpty()) {
                if (lead.getEmail() != null && !lead.getEmail().isBlank()) { computed += 15; reasons.add("Work email present (+15)"); }
                if (lead.getJobTitle() != null && !lead.getJobTitle().isBlank()) { computed += 15; reasons.add("Job title present (+15)"); }
                if (signalCount > 0) { int pts = (int) Math.min(30, signalCount * 15); computed += pts; reasons.add("Intent signals x" + signalCount + " (+" + pts + ")"); }
                if (touchCount > 0) { int pts = (int) Math.min(20, touchCount * 10); computed += pts; reasons.add("Campaign touches x" + touchCount + " (+" + pts + ")"); }
            }

            int bounded = Math.max(0, Math.min(100, computed));
            LeadPriority newPriority = bounded >= 70 ? LeadPriority.HIGH : (bounded >= 40 ? LeadPriority.MEDIUM : LeadPriority.LOW);
            if (bounded != previous || newPriority != lead.getPriority()) {
                lead.applyScore(bounded, newPriority);
                leads.save(lead);
                updated++;
                scoreHistory.save(new MarketingLeadScoreHistory(
                    UUID.randomUUID(), orgId, lead.getId(), previous, bounded,
                    String.join("; ", reasons), tenant.subject()
                ));
            }
        }
        return new LeadScoreRecalcResponse(orgLeads.size(), updated, scoreHistory.findTop50ByOrganizationIdOrderByCreatedAtDesc(orgId));
    }

    private boolean matchesRule(Lead lead, long signalCount, long touchCount, MarketingLeadScoringRule rule) {
        String val = rule.getConditionValue() != null ? rule.getConditionValue().trim().toLowerCase(Locale.ROOT) : "";
        return switch (rule.getConditionField()) {
            case "EMAIL_PRESENT" -> lead.getEmail() != null && !lead.getEmail().isBlank();
            case "PHONE_PRESENT" -> lead.getPhone() != null && !lead.getPhone().isBlank();
            case "COMPANY_PRESENT" -> (lead.getCompanyName() != null && !lead.getCompanyName().isBlank()) || lead.getCompany() != null;
            case "JOB_TITLE" -> matchString(lead.getJobTitle(), rule.getOperator(), val);
            case "SOURCE" -> matchString(lead.getSource(), rule.getOperator(), val);
            case "STATUS" -> matchString(lead.getStatus().name(), rule.getOperator(), val);
            case "INTENT_SIGNALS" -> signalCount >= parseLongOrDefault(val, 1L);
            case "CAMPAIGN_TOUCHES" -> touchCount >= parseLongOrDefault(val, 1L);
            default -> false;
        };
    }

    private static boolean matchString(String field, String op, String target) {
        if (field == null || field.isBlank()) return false;
        String lower = field.toLowerCase(Locale.ROOT);
        if ("EQUALS".equals(op)) return lower.equals(target);
        if ("EXISTS".equals(op)) return true;
        return !target.isBlank() && lower.contains(target);
    }

    private static long parseLongOrDefault(String v, long def) {
        try {
            return v.isBlank() ? def : Long.parseLong(v);
        } catch (NumberFormatException ex) {
            return def;
        }
    }
}
