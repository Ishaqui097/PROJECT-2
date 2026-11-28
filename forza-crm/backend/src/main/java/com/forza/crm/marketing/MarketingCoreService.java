package com.forza.crm.marketing;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import com.forza.crm.deal.Deal;
import com.forza.crm.deal.DealRepository;
import com.forza.crm.deal.DealStage;
import com.forza.crm.lead.Lead;
import com.forza.crm.lead.LeadRepository;
import com.forza.crm.marketing.MarketingDtos.BrandAssetRequest;
import com.forza.crm.marketing.MarketingDtos.BrandConsistencyRequest;
import com.forza.crm.marketing.MarketingDtos.BrandConsistencyResponse;
import com.forza.crm.marketing.MarketingDtos.BrandProfileRequest;
import com.forza.crm.marketing.MarketingDtos.CampaignMemberRequest;
import com.forza.crm.marketing.MarketingDtos.CampaignMetricsResponse;
import com.forza.crm.marketing.MarketingDtos.CampaignRequest;
import com.forza.crm.marketing.MarketingDtos.MarketingAnalyticsResponse;
import com.forza.crm.security.TenantContext;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class MarketingCoreService {
    private final MarketingCampaignRepository campaigns;
    private final MarketingCampaignMemberRepository members;
    private final MarketingBrandProfileRepository brandProfiles;
    private final MarketingBrandAssetRepository brandAssets;
    private final MarketingEmailCampaignRepository emailCampaigns;
    private final MarketingSmsCampaignRepository smsCampaigns;
    private final MarketingAdCampaignRepository adCampaigns;
    private final MarketingEventRegistrationRepository eventRegistrations;
    private final MarketingCtaRepository ctas;
    private final MarketingBuyerIntentSignalRepository intentSignals;
    private final DealRepository deals;
    private final LeadRepository leads;

    public MarketingCoreService(
        MarketingCampaignRepository campaigns,
        MarketingCampaignMemberRepository members,
        MarketingBrandProfileRepository brandProfiles,
        MarketingBrandAssetRepository brandAssets,
        MarketingEmailCampaignRepository emailCampaigns,
        MarketingSmsCampaignRepository smsCampaigns,
        MarketingAdCampaignRepository adCampaigns,
        MarketingEventRegistrationRepository eventRegistrations,
        MarketingCtaRepository ctas,
        MarketingBuyerIntentSignalRepository intentSignals,
        DealRepository deals,
        LeadRepository leads
    ) {
        this.campaigns = campaigns;
        this.members = members;
        this.brandProfiles = brandProfiles;
        this.brandAssets = brandAssets;
        this.emailCampaigns = emailCampaigns;
        this.smsCampaigns = smsCampaigns;
        this.adCampaigns = adCampaigns;
        this.eventRegistrations = eventRegistrations;
        this.ctas = ctas;
        this.intentSignals = intentSignals;
        this.deals = deals;
        this.leads = leads;
    }

    @Transactional(readOnly = true)
    public List<CampaignMetricsResponse> listCampaigns(TenantContext tenant) {
        UUID orgId = tenant.organizationId();
        List<MarketingCampaign> list = campaigns.findByOrganizationIdOrderByUpdatedAtDesc(orgId);
        Map<UUID, Deal> dealMap = new LinkedHashMap<>();
        for (Deal d : deals.findByOrganizationIdOrderByUpdatedAtDesc(orgId)) {
            dealMap.put(d.getId(), d);
        }
        List<MarketingCampaignMember> allMembers = members.findByOrganizationIdOrderByCreatedAtDesc(orgId);
        List<CampaignMetricsResponse> out = new ArrayList<>();
        for (MarketingCampaign c : list) {
            out.add(computeCampaignMetrics(c, allMembers, dealMap));
        }
        return out;
    }

    @Transactional
    public MarketingCampaign createCampaign(TenantContext tenant, CampaignRequest req) {
        if (req.name() == null || req.name().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Campaign name is required.");
        }
        return campaigns.save(new MarketingCampaign(
            UUID.randomUUID(),
            tenant.organizationId(),
            req.name().trim(),
            req.channel() != null ? req.channel().trim().toUpperCase(Locale.ROOT) : "MULTI_CHANNEL",
            req.objective() != null ? req.objective().trim().toUpperCase(Locale.ROOT) : "LEAD_GEN",
            req.status() != null ? req.status().trim().toUpperCase(Locale.ROOT) : "DRAFT",
            req.budget() != null ? req.budget() : BigDecimal.ZERO,
            req.actualSpend() != null ? req.actualSpend() : BigDecimal.ZERO,
            req.startDate(),
            req.endDate(),
            tenant.subject(),
            req.targetSegmentId(),
            req.utmCampaign(),
            req.description()
        ));
    }

    @Transactional
    public MarketingCampaign updateCampaign(TenantContext tenant, UUID id, CampaignRequest req) {
        MarketingCampaign c = campaigns.findByIdAndOrganizationId(id, tenant.organizationId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Campaign not found."));
        c.update(
            req.name() != null && !req.name().isBlank() ? req.name().trim() : c.getName(),
            req.channel() != null ? req.channel().trim().toUpperCase(Locale.ROOT) : c.getChannel(),
            req.objective() != null ? req.objective().trim().toUpperCase(Locale.ROOT) : c.getObjective(),
            req.status() != null ? req.status().trim().toUpperCase(Locale.ROOT) : c.getStatus(),
            req.budget() != null ? req.budget() : c.getBudget(),
            req.actualSpend() != null ? req.actualSpend() : c.getActualSpend(),
            req.startDate() != null ? req.startDate() : c.getStartDate(),
            req.endDate() != null ? req.endDate() : c.getEndDate(),
            c.getOwnerSubject(),
            req.targetSegmentId() != null ? req.targetSegmentId() : c.getTargetSegmentId(),
            req.utmCampaign() != null ? req.utmCampaign() : c.getUtmCampaign(),
            req.description() != null ? req.description() : c.getDescription()
        );
        return campaigns.save(c);
    }

    @Transactional
    public MarketingCampaign changeCampaignStatus(TenantContext tenant, UUID id, String status) {
        MarketingCampaign c = campaigns.findByIdAndOrganizationId(id, tenant.organizationId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Campaign not found."));
        c.setStatus(status.trim().toUpperCase(Locale.ROOT));
        return campaigns.save(c);
    }

    @Transactional
    public void deleteCampaign(TenantContext tenant, UUID id) {
        MarketingCampaign c = campaigns.findByIdAndOrganizationId(id, tenant.organizationId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Campaign not found."));
        campaigns.delete(c);
    }

    @Transactional
    public MarketingCampaignMember addCampaignMember(TenantContext tenant, UUID campaignId, CampaignMemberRequest req) {
        campaigns.findByIdAndOrganizationId(campaignId, tenant.organizationId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Campaign not found."));
        if (req.leadId() == null && req.contactId() == null && req.companyId() == null && req.dealId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "At least one CRM record ID is required.");
        }
        return members.save(new MarketingCampaignMember(
            UUID.randomUUID(),
            tenant.organizationId(),
            campaignId,
            req.leadId(),
            req.contactId(),
            req.companyId(),
            req.dealId(),
            req.touchType() != null ? req.touchType().trim().toUpperCase(Locale.ROOT) : "MULTI_TOUCH",
            req.attributedWeight() != null ? req.attributedWeight() : BigDecimal.ONE
        ));
    }

    @Transactional(readOnly = true)
    public Optional<MarketingBrandProfile> getBrandProfile(TenantContext tenant) {
        return brandProfiles.findFirstByOrganizationIdOrderByUpdatedAtDesc(tenant.organizationId());
    }

    @Transactional
    public MarketingBrandProfile upsertBrandProfile(TenantContext tenant, BrandProfileRequest req) {
        if (req.brandName() == null || req.brandName().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Brand name is required.");
        }
        Optional<MarketingBrandProfile> existing = brandProfiles.findFirstByOrganizationIdOrderByUpdatedAtDesc(tenant.organizationId());
        if (existing.isPresent()) {
            MarketingBrandProfile profile = existing.get();
            profile.update(
                req.brandName().trim(),
                req.tagline(),
                req.primaryColor() != null && !req.primaryColor().isBlank() ? req.primaryColor().trim() : "#147d68",
                req.secondaryColor() != null && !req.secondaryColor().isBlank() ? req.secondaryColor().trim() : "#172733",
                req.logoUrl(),
                req.toneOfVoice() != null && !req.toneOfVoice().isBlank() ? req.toneOfVoice().trim() : "Clear, authoritative, customer-centric",
                req.targetAudience(),
                req.messagingGuidelines(),
                req.approvedClaims(),
                req.forbiddenTerms(),
                tenant.subject()
            );
            return brandProfiles.save(profile);
        }
        return brandProfiles.save(new MarketingBrandProfile(
            UUID.randomUUID(),
            tenant.organizationId(),
            req.brandName().trim(),
            req.tagline(),
            req.primaryColor() != null && !req.primaryColor().isBlank() ? req.primaryColor().trim() : "#147d68",
            req.secondaryColor() != null && !req.secondaryColor().isBlank() ? req.secondaryColor().trim() : "#172733",
            req.logoUrl(),
            req.toneOfVoice() != null && !req.toneOfVoice().isBlank() ? req.toneOfVoice().trim() : "Clear, authoritative, customer-centric",
            req.targetAudience(),
            req.messagingGuidelines(),
            req.approvedClaims(),
            req.forbiddenTerms(),
            true,
            tenant.subject()
        ));
    }

    @Transactional(readOnly = true)
    public List<MarketingBrandAsset> listBrandAssets(TenantContext tenant) {
        return brandAssets.findByOrganizationIdOrderByCreatedAtDesc(tenant.organizationId());
    }

    @Transactional
    public MarketingBrandAsset createBrandAsset(TenantContext tenant, BrandAssetRequest req) {
        if (req.name() == null || req.name().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Asset name is required.");
        }
        UUID profileId = brandProfiles.findFirstByOrganizationIdOrderByUpdatedAtDesc(tenant.organizationId())
            .map(MarketingBrandProfile::getId).orElse(null);
        return brandAssets.save(new MarketingBrandAsset(
            UUID.randomUUID(),
            tenant.organizationId(),
            profileId,
            req.name().trim(),
            req.assetType() != null ? req.assetType().trim().toUpperCase(Locale.ROOT) : "COPY_BLOCK",
            req.url(),
            req.contentText(),
            req.tags(),
            req.approved() == null || req.approved()
        ));
    }

    @Transactional
    public void deleteBrandAsset(TenantContext tenant, UUID id) {
        MarketingBrandAsset asset = brandAssets.findByIdAndOrganizationId(id, tenant.organizationId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Brand asset not found."));
        brandAssets.delete(asset);
    }

    @Transactional(readOnly = true)
    public BrandConsistencyResponse checkBrandConsistency(TenantContext tenant, BrandConsistencyRequest req) {
        String text = req.text() != null ? req.text() : "";
        Optional<MarketingBrandProfile> profileOpt = brandProfiles.findFirstByOrganizationIdOrderByUpdatedAtDesc(tenant.organizationId());
        List<String> violations = new ArrayList<>();
        List<String> suggestions = new ArrayList<>();
        int score = 100;

        if (text.isBlank()) {
            return new BrandConsistencyResponse(false, 0, List.of("Content is empty."), List.of("Provide copy to evaluate against brand guidelines."));
        }
        if (profileOpt.isEmpty()) {
            return new BrandConsistencyResponse(true, 75, List.of(), List.of("Configure a Brand Profile first to enforce forbidden terms, tone of voice, and approved claims."));
        }
        MarketingBrandProfile profile = profileOpt.get();
        String lower = text.toLowerCase(Locale.ROOT);
        if (profile.getForbiddenTerms() != null && !profile.getForbiddenTerms().isBlank()) {
            for (String term : profile.getForbiddenTerms().split(",")) {
                String t = term.trim();
                if (!t.isBlank() && lower.contains(t.toLowerCase(Locale.ROOT))) {
                    violations.add("Contains forbidden term: \"" + t + "\"");
                    score -= 25;
                }
            }
        }
        if (profile.getBrandName() != null && !lower.contains(profile.getBrandName().toLowerCase(Locale.ROOT))) {
            suggestions.add("Consider mentioning your brand name (" + profile.getBrandName() + ") explicitly.");
            score -= 5;
        }
        if (profile.getToneOfVoice() != null) {
            suggestions.add("Verify copy matches configured tone of voice: " + profile.getToneOfVoice());
        }
        return new BrandConsistencyResponse(violations.isEmpty(), Math.max(0, score), violations, suggestions);
    }

    @Transactional(readOnly = true)
    public MarketingAnalyticsResponse getAnalytics(TenantContext tenant) {
        UUID orgId = tenant.organizationId();
        List<CampaignMetricsResponse> breakdown = listCampaigns(tenant);
        BigDecimal totalBudget = BigDecimal.ZERO;
        BigDecimal totalSpend = BigDecimal.ZERO;
        BigDecimal pipelineInfluenced = BigDecimal.ZERO;
        BigDecimal wonRevenue = BigDecimal.ZERO;
        long activeCount = 0;
        Map<String, Long> byChannel = new LinkedHashMap<>();

        for (CampaignMetricsResponse item : breakdown) {
            MarketingCampaign c = item.campaign();
            if ("ACTIVE".equals(c.getStatus())) activeCount++;
            totalBudget = totalBudget.add(c.getBudget());
            totalSpend = totalSpend.add(c.getActualSpend());
            pipelineInfluenced = pipelineInfluenced.add(item.pipelineValue());
            wonRevenue = wonRevenue.add(item.wonRevenue());
            byChannel.merge(c.getChannel(), 1L, Long::sum);
        }

        List<MarketingCampaignMember> allMembers = members.findByOrganizationIdOrderByCreatedAtDesc(orgId);
        long attributedLeads = allMembers.stream().filter(m -> m.getLeadId() != null).map(MarketingCampaignMember::getLeadId).distinct().count();
        long influencedDeals = allMembers.stream().filter(m -> m.getDealId() != null).map(MarketingCampaignMember::getDealId).distinct().count();

        long emailSent = emailCampaigns.findByOrganizationIdOrderByUpdatedAtDesc(orgId).stream().mapToLong(MarketingEmailCampaign::getSentCount).sum();
        long emailSuppressed = emailCampaigns.findByOrganizationIdOrderByUpdatedAtDesc(orgId).stream().mapToLong(MarketingEmailCampaign::getSuppressedCount).sum();
        long smsSent = smsCampaigns.findByOrganizationIdOrderByUpdatedAtDesc(orgId).stream().mapToLong(MarketingSmsCampaign::getSentCount).sum();
        long adConversions = adCampaigns.findByOrganizationIdOrderByUpdatedAtDesc(orgId).stream().mapToLong(MarketingAdCampaign::getConversions).sum();
        long eventRegs = eventRegistrations.findByOrganizationIdOrderByCreatedAtDesc(orgId).size();
        long ctaSubs = ctas.findByOrganizationIdOrderByUpdatedAtDesc(orgId).stream().mapToLong(MarketingCta::getSubmissionsCount).sum();
        long highIntent = intentSignals.findByOrganizationIdOrderByOccurredAtDesc(orgId).stream().filter(s -> s.getStrengthScore() >= 70).count();

        Map<String, Long> leadsBySource = new LinkedHashMap<>();
        for (Lead l : leads.search(orgId, null, null, null, null, PageRequest.of(0, 500)).getContent()) {
            String src = l.getSource() != null && !l.getSource().isBlank() ? l.getSource() : "Unspecified";
            leadsBySource.merge(src, 1L, Long::sum);
        }

        Double roi = totalSpend.compareTo(BigDecimal.ZERO) > 0
            ? wonRevenue.subtract(totalSpend).divide(totalSpend, 4, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100)).doubleValue()
            : null;

        return new MarketingAnalyticsResponse(
            breakdown.size(), activeCount, totalBudget, totalSpend, attributedLeads, influencedDeals,
            pipelineInfluenced, wonRevenue, roi, emailSent, emailSuppressed, smsSent,
            adConversions, eventRegs, ctaSubs, highIntent, byChannel, leadsBySource, breakdown,
            "Metrics combine directly linked CRM campaign members, closed-won Deal revenue, and persisted campaign spend."
        );
    }

    private CampaignMetricsResponse computeCampaignMetrics(MarketingCampaign c, List<MarketingCampaignMember> allMembers, Map<UUID, Deal> dealMap) {
        List<MarketingCampaignMember> campMembers = allMembers.stream().filter(m -> m.getCampaignId().equals(c.getId())).toList();
        long leadsCount = campMembers.stream().filter(m -> m.getLeadId() != null).map(MarketingCampaignMember::getLeadId).distinct().count();
        long contactsCount = campMembers.stream().filter(m -> m.getContactId() != null).map(MarketingCampaignMember::getContactId).distinct().count();
        List<UUID> dealIds = campMembers.stream().filter(m -> m.getDealId() != null).map(MarketingCampaignMember::getDealId).distinct().toList();
        BigDecimal pipeline = BigDecimal.ZERO;
        BigDecimal won = BigDecimal.ZERO;
        for (UUID dealId : dealIds) {
            Deal d = dealMap.get(dealId);
            if (d == null) continue;
            if (d.getStage() == DealStage.CLOSED_WON) {
                won = won.add(d.getAmount());
            } else if (d.getStage() != DealStage.CLOSED_LOST) {
                pipeline = pipeline.add(d.getAmount());
            }
        }
        Double roi = c.getActualSpend().compareTo(BigDecimal.ZERO) > 0
            ? won.subtract(c.getActualSpend()).divide(c.getActualSpend(), 4, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100)).doubleValue()
            : null;
        return new CampaignMetricsResponse(c, campMembers.size(), leadsCount, contactsCount, dealIds.size(), pipeline, won, roi);
    }
}
