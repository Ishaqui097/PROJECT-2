package com.forza.crm.marketing;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import com.forza.crm.activity.Activity;
import com.forza.crm.marketing.MarketingDtos.*;
import com.forza.crm.security.TenantAccessService;
import com.forza.crm.security.TenantContext;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/marketing")
public class MarketingController {
    private final TenantAccessService tenantAccess;
    private final MarketingIntegrationService integrationService;
    private final MarketingAudienceService audienceService;
    private final MarketingCoreService coreService;
    private final MarketingChannelService channelService;
    private final MarketingGrowthService growthService;

    public MarketingController(
        TenantAccessService tenantAccess,
        MarketingIntegrationService integrationService,
        MarketingAudienceService audienceService,
        MarketingCoreService coreService,
        MarketingChannelService channelService,
        MarketingGrowthService growthService
    ) {
        this.tenantAccess = tenantAccess;
        this.integrationService = integrationService;
        this.audienceService = audienceService;
        this.coreService = coreService;
        this.channelService = channelService;
        this.growthService = growthService;
    }

    // --- Integrations ---
    @GetMapping("/integrations")
    public List<IntegrationStatusResponse> listIntegrations(@AuthenticationPrincipal Jwt jwt) {
        return integrationService.listAndSync(tenantAccess.require(jwt));
    }

    @PutMapping("/integrations")
    public IntegrationStatusResponse updateIntegration(@AuthenticationPrincipal Jwt jwt, @RequestBody UpdateIntegrationRequest req) {
        return integrationService.updateConfig(tenantAccess.require(jwt), req);
    }

    // --- Brand Management ---
    @GetMapping("/brand")
    public ResponseEntity<?> getBrand(@AuthenticationPrincipal Jwt jwt) {
        TenantContext tenant = tenantAccess.require(jwt);
        return ResponseEntity.ok(Map.of(
            "profile", coreService.getBrandProfile(tenant).orElse(null),
            "assets", coreService.listBrandAssets(tenant)
        ));
    }

    @PutMapping("/brand/profile")
    public MarketingBrandProfile upsertBrandProfile(@AuthenticationPrincipal Jwt jwt, @RequestBody BrandProfileRequest req) {
        return coreService.upsertBrandProfile(tenantAccess.require(jwt), req);
    }

    @PostMapping("/brand/assets")
    @ResponseStatus(HttpStatus.CREATED)
    public MarketingBrandAsset createBrandAsset(@AuthenticationPrincipal Jwt jwt, @RequestBody BrandAssetRequest req) {
        return coreService.createBrandAsset(tenantAccess.require(jwt), req);
    }

    @DeleteMapping("/brand/assets/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteBrandAsset(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        coreService.deleteBrandAsset(tenantAccess.require(jwt), id);
    }

    @PostMapping("/brand/check")
    public BrandConsistencyResponse checkBrand(@AuthenticationPrincipal Jwt jwt, @RequestBody BrandConsistencyRequest req) {
        return coreService.checkBrandConsistency(tenantAccess.require(jwt), req);
    }

    // --- Segments, Consent & Audience Import/Export ---
    @GetMapping("/segments")
    public List<MarketingSegment> listSegments(@AuthenticationPrincipal Jwt jwt) {
        return audienceService.listSegments(tenantAccess.require(jwt));
    }

    @PostMapping("/segments")
    @ResponseStatus(HttpStatus.CREATED)
    public MarketingSegment createSegment(@AuthenticationPrincipal Jwt jwt, @RequestBody SegmentRequest req) {
        return audienceService.createSegment(tenantAccess.require(jwt), req);
    }

    @PutMapping("/segments/{id}")
    public MarketingSegment updateSegment(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @RequestBody SegmentRequest req) {
        return audienceService.updateSegment(tenantAccess.require(jwt), id, req);
    }

    @DeleteMapping("/segments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSegment(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        audienceService.deleteSegment(tenantAccess.require(jwt), id);
    }

    @GetMapping("/segments/{id}/evaluate")
    public SegmentEvaluationResponse evaluateSegment(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return audienceService.evaluateSegment(tenantAccess.require(jwt), id);
    }

    @GetMapping("/segments/{id}/export")
    public ResponseEntity<byte[]> exportSegment(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        byte[] csv = audienceService.exportSegmentCsv(tenantAccess.require(jwt), id);
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"segment-" + id + ".csv\"")
            .contentType(MediaType.parseMediaType("text/csv"))
            .body(csv);
    }

    @PostMapping("/audience/import")
    public AudienceImportResponse importAudience(@AuthenticationPrincipal Jwt jwt, @RequestBody AudienceImportRequest req) {
        return audienceService.importAudienceCsv(tenantAccess.require(jwt), req);
    }

    @GetMapping("/consents")
    public List<MarketingConsentPreference> listConsents(@AuthenticationPrincipal Jwt jwt) {
        return audienceService.listConsents(tenantAccess.require(jwt));
    }

    @PostMapping("/consents")
    public MarketingConsentPreference upsertConsent(@AuthenticationPrincipal Jwt jwt, @RequestBody ConsentRequest req) {
        return audienceService.upsertConsent(tenantAccess.require(jwt), req);
    }

    // --- Campaigns & Analytics ---
    @GetMapping("/campaigns")
    public List<CampaignMetricsResponse> listCampaigns(@AuthenticationPrincipal Jwt jwt) {
        return coreService.listCampaigns(tenantAccess.require(jwt));
    }

    @PostMapping("/campaigns")
    @ResponseStatus(HttpStatus.CREATED)
    public MarketingCampaign createCampaign(@AuthenticationPrincipal Jwt jwt, @RequestBody CampaignRequest req) {
        return coreService.createCampaign(tenantAccess.require(jwt), req);
    }

    @PutMapping("/campaigns/{id}")
    public MarketingCampaign updateCampaign(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @RequestBody CampaignRequest req) {
        return coreService.updateCampaign(tenantAccess.require(jwt), id, req);
    }

    @PostMapping("/campaigns/{id}/status")
    public MarketingCampaign changeCampaignStatus(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @RequestBody Map<String, String> body) {
        return coreService.changeCampaignStatus(tenantAccess.require(jwt), id, body.getOrDefault("status", "ACTIVE"));
    }

    @DeleteMapping("/campaigns/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCampaign(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        coreService.deleteCampaign(tenantAccess.require(jwt), id);
    }

    @PostMapping("/campaigns/{id}/members")
    @ResponseStatus(HttpStatus.CREATED)
    public MarketingCampaignMember addCampaignMember(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @RequestBody CampaignMemberRequest req) {
        return coreService.addCampaignMember(tenantAccess.require(jwt), id, req);
    }

    @GetMapping("/analytics")
    public MarketingAnalyticsResponse analytics(@AuthenticationPrincipal Jwt jwt) {
        return coreService.getAnalytics(tenantAccess.require(jwt));
    }

    // --- Email Marketing ---
    @GetMapping("/email/templates")
    public List<MarketingEmailTemplate> listEmailTemplates(@AuthenticationPrincipal Jwt jwt) {
        return channelService.listEmailTemplates(tenantAccess.require(jwt));
    }

    @PostMapping("/email/templates")
    @ResponseStatus(HttpStatus.CREATED)
    public MarketingEmailTemplate createEmailTemplate(@AuthenticationPrincipal Jwt jwt, @RequestBody EmailTemplateRequest req) {
        return channelService.createEmailTemplate(tenantAccess.require(jwt), req);
    }

    @DeleteMapping("/email/templates/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteEmailTemplate(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        channelService.deleteEmailTemplate(tenantAccess.require(jwt), id);
    }

    @GetMapping("/email/campaigns")
    public List<MarketingEmailCampaign> listEmailCampaigns(@AuthenticationPrincipal Jwt jwt) {
        return channelService.listEmailCampaigns(tenantAccess.require(jwt));
    }

    @PostMapping("/email/campaigns")
    @ResponseStatus(HttpStatus.CREATED)
    public MarketingEmailCampaign createEmailCampaign(@AuthenticationPrincipal Jwt jwt, @RequestBody EmailCampaignRequest req) {
        return channelService.createEmailCampaign(tenantAccess.require(jwt), req);
    }

    @PostMapping("/email/campaigns/{id}/send")
    public MarketingEmailCampaign sendEmailCampaign(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return channelService.sendEmailCampaign(tenantAccess.require(jwt), id);
    }

    @GetMapping("/email/campaigns/{id}/deliveries")
    public List<MarketingEmailDelivery> listEmailDeliveries(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return channelService.listEmailDeliveries(tenantAccess.require(jwt), id);
    }

    // --- SMS Marketing ---
    @GetMapping("/sms/campaigns")
    public List<MarketingSmsCampaign> listSmsCampaigns(@AuthenticationPrincipal Jwt jwt) {
        return channelService.listSmsCampaigns(tenantAccess.require(jwt));
    }

    @PostMapping("/sms/campaigns")
    @ResponseStatus(HttpStatus.CREATED)
    public MarketingSmsCampaign createSmsCampaign(@AuthenticationPrincipal Jwt jwt, @RequestBody SmsCampaignRequest req) {
        return channelService.createSmsCampaign(tenantAccess.require(jwt), req);
    }

    @PostMapping("/sms/campaigns/{id}/send")
    public MarketingSmsCampaign sendSmsCampaign(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return channelService.sendSmsCampaign(tenantAccess.require(jwt), id);
    }

    // --- Ads ---
    @GetMapping("/ads")
    public List<MarketingAdCampaign> listAds(@AuthenticationPrincipal Jwt jwt) {
        return channelService.listAdCampaigns(tenantAccess.require(jwt));
    }

    @PostMapping("/ads")
    @ResponseStatus(HttpStatus.CREATED)
    public MarketingAdCampaign createAd(@AuthenticationPrincipal Jwt jwt, @RequestBody AdCampaignRequest req) {
        return channelService.createAdCampaign(tenantAccess.require(jwt), req);
    }

    @DeleteMapping("/ads/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAd(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        channelService.deleteAdCampaign(tenantAccess.require(jwt), id);
    }

    // --- AEO & SEO ---
    @GetMapping("/aeo")
    public List<MarketingAeoTopic> listAeo(@AuthenticationPrincipal Jwt jwt) {
        return growthService.listAeoTopics(tenantAccess.require(jwt));
    }

    @PostMapping("/aeo")
    @ResponseStatus(HttpStatus.CREATED)
    public MarketingAeoTopic createAeo(@AuthenticationPrincipal Jwt jwt, @RequestBody AeoTopicRequest req) {
        return growthService.createAeoTopic(tenantAccess.require(jwt), req);
    }

    @PostMapping("/aeo/{id}/analyze")
    public MarketingAeoTopic analyzeAeo(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return growthService.analyzeAeoTopic(tenantAccess.require(jwt), id);
    }

    @DeleteMapping("/aeo/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAeo(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        growthService.deleteAeoTopic(tenantAccess.require(jwt), id);
    }

    @GetMapping("/seo")
    public List<MarketingSeoItem> listSeo(@AuthenticationPrincipal Jwt jwt) {
        return growthService.listSeoItems(tenantAccess.require(jwt));
    }

    @PostMapping("/seo")
    @ResponseStatus(HttpStatus.CREATED)
    public MarketingSeoItem createSeo(@AuthenticationPrincipal Jwt jwt, @RequestBody SeoItemRequest req) {
        return growthService.createSeoItem(tenantAccess.require(jwt), req);
    }

    @DeleteMapping("/seo/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSeo(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        growthService.deleteSeoItem(tenantAccess.require(jwt), id);
    }

    // --- Events ---
    @GetMapping("/events")
    public List<MarketingEvent> listEvents(@AuthenticationPrincipal Jwt jwt) {
        return growthService.listEvents(tenantAccess.require(jwt));
    }

    @PostMapping("/events")
    @ResponseStatus(HttpStatus.CREATED)
    public MarketingEvent createEvent(@AuthenticationPrincipal Jwt jwt, @RequestBody EventRequest req) {
        return growthService.createEvent(tenantAccess.require(jwt), req);
    }

    @GetMapping("/events/{id}/registrations")
    public List<MarketingEventRegistration> listEventRegs(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return growthService.listEventRegistrations(tenantAccess.require(jwt), id);
    }

    @PostMapping("/events/{id}/registrations")
    @ResponseStatus(HttpStatus.CREATED)
    public MarketingEventRegistration registerAttendee(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @RequestBody EventRegistrationRequest req) {
        return growthService.registerAttendee(tenantAccess.require(jwt), id, req);
    }

    @PostMapping("/events/registrations/{registrationId}/sync")
    public MarketingEventRegistration syncRegistration(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID registrationId, @RequestBody(required = false) Map<String, String> body) {
        return growthService.syncRegistrationToCrm(tenantAccess.require(jwt), registrationId, body != null ? body.get("status") : null);
    }

    // --- CTAs ---
    @GetMapping("/ctas")
    public List<MarketingCta> listCtas(@AuthenticationPrincipal Jwt jwt) {
        return growthService.listCtas(tenantAccess.require(jwt));
    }

    @PostMapping("/ctas")
    @ResponseStatus(HttpStatus.CREATED)
    public MarketingCta createCta(@AuthenticationPrincipal Jwt jwt, @RequestBody CtaRequest req) {
        return growthService.createCta(tenantAccess.require(jwt), req);
    }

    @PostMapping("/ctas/{slug}/submit")
    public CtaSubmitResponse submitCtaAuthenticated(@AuthenticationPrincipal Jwt jwt, @PathVariable String slug, @RequestBody CtaSubmitRequest req) {
        TenantContext tenant = tenantAccess.require(jwt);
        return growthService.submitCta(tenant.organizationId(), slug, req, tenant.subject());
    }

    @PostMapping("/public/cta/{orgId}/{slug}/submit")
    public CtaSubmitResponse submitCtaPublic(@PathVariable UUID orgId, @PathVariable String slug, @RequestBody CtaSubmitRequest req) {
        return growthService.submitCta(orgId, slug, req, "public-cta");
    }

    @DeleteMapping("/ctas/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCta(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        growthService.deleteCta(tenantAccess.require(jwt), id);
    }

    // --- Buyer Intent ---
    @GetMapping("/intent")
    public ResponseEntity<?> listIntent(@AuthenticationPrincipal Jwt jwt) {
        TenantContext tenant = tenantAccess.require(jwt);
        return ResponseEntity.ok(Map.of(
            "signals", growthService.listIntentSignals(tenant),
            "accounts", growthService.listAccountIntentSummaries(tenant)
        ));
    }

    @PostMapping("/intent")
    @ResponseStatus(HttpStatus.CREATED)
    public MarketingBuyerIntentSignal recordIntent(@AuthenticationPrincipal Jwt jwt, @RequestBody BuyerIntentRequest req) {
        return growthService.recordIntentSignal(tenantAccess.require(jwt), req);
    }

    @PostMapping("/intent/followup")
    @ResponseStatus(HttpStatus.CREATED)
    public Activity createIntentFollowup(@AuthenticationPrincipal Jwt jwt, @RequestBody Map<String, String> body) {
        UUID companyId = body.get("companyId") != null && !body.get("companyId").isBlank() ? UUID.fromString(body.get("companyId")) : null;
        UUID leadId = body.get("leadId") != null && !body.get("leadId").isBlank() ? UUID.fromString(body.get("leadId")) : null;
        return growthService.createIntentFollowupTask(tenantAccess.require(jwt), companyId, leadId, body.get("summary"));
    }

    // --- Lead Scoring ---
    @GetMapping("/lead-scoring")
    public ResponseEntity<?> getLeadScoring(@AuthenticationPrincipal Jwt jwt) {
        TenantContext tenant = tenantAccess.require(jwt);
        return ResponseEntity.ok(Map.of(
            "rules", growthService.listScoringRules(tenant),
            "history", growthService.listScoreHistory(tenant)
        ));
    }

    @PostMapping("/lead-scoring/rules")
    @ResponseStatus(HttpStatus.CREATED)
    public MarketingLeadScoringRule createScoringRule(@AuthenticationPrincipal Jwt jwt, @RequestBody LeadScoringRuleRequest req) {
        return growthService.createScoringRule(tenantAccess.require(jwt), req);
    }

    @PostMapping("/lead-scoring/rules/{id}/toggle")
    public MarketingLeadScoringRule toggleScoringRule(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return growthService.toggleScoringRule(tenantAccess.require(jwt), id);
    }

    @DeleteMapping("/lead-scoring/rules/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteScoringRule(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        growthService.deleteScoringRule(tenantAccess.require(jwt), id);
    }

    @PostMapping("/lead-scoring/recalculate")
    public LeadScoreRecalcResponse recalculateLeadScores(@AuthenticationPrincipal Jwt jwt) {
        return growthService.recalculateLeadScores(tenantAccess.require(jwt));
    }
}
