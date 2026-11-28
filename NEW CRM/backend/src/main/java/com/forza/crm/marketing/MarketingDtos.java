package com.forza.crm.marketing;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class MarketingDtos {
    private MarketingDtos() {}

    public record IntegrationStatusResponse(
        String providerKey,
        String category,
        String displayName,
        String status,
        boolean hasCredentials,
        String configJson,
        String statusMessage,
        Instant lastCheckedAt
    ) {}

    public record UpdateIntegrationRequest(
        String providerKey,
        String configJson,
        Boolean enabled
    ) {}

    public record BrandProfileRequest(
        String brandName,
        String tagline,
        String primaryColor,
        String secondaryColor,
        String logoUrl,
        String toneOfVoice,
        String targetAudience,
        String messagingGuidelines,
        String approvedClaims,
        String forbiddenTerms
    ) {}

    public record BrandAssetRequest(
        String name,
        String assetType,
        String url,
        String contentText,
        String tags,
        Boolean approved
    ) {}

    public record BrandConsistencyRequest(String text) {}

    public record BrandConsistencyResponse(
        boolean compliant,
        int score,
        List<String> violations,
        List<String> suggestions
    ) {}

    public record SegmentRequest(
        String name,
        String description,
        String targetEntity,
        String criteriaJson,
        Boolean isDynamic
    ) {}

    public record SegmentMemberPreview(
        UUID id,
        String entityType,
        String fullName,
        String email,
        String phone,
        String companyName,
        String status,
        Integer score,
        boolean emailOptedIn,
        boolean smsOptedIn,
        boolean suppressed
    ) {}

    public record SegmentEvaluationResponse(
        MarketingSegment segment,
        int matchedCount,
        int emailEligibleCount,
        int smsEligibleCount,
        List<SegmentMemberPreview> members
    ) {}

    public record ConsentRequest(
        String email,
        String phone,
        UUID contactId,
        UUID leadId,
        Boolean emailOptedIn,
        Boolean smsOptedIn,
        Boolean suppressed,
        String suppressionReason,
        String consentSource
    ) {}

    public record AudienceImportRequest(
        String csvContent,
        String defaultSource,
        UUID campaignId
    ) {}

    public record AudienceImportResponse(
        int processed,
        int createdLeads,
        int skippedDuplicates,
        int errors,
        List<String> messages
    ) {}

    public record CampaignRequest(
        String name,
        String channel,
        String objective,
        String status,
        BigDecimal budget,
        BigDecimal actualSpend,
        LocalDate startDate,
        LocalDate endDate,
        UUID targetSegmentId,
        String utmCampaign,
        String description
    ) {}

    public record CampaignMemberRequest(
        UUID leadId,
        UUID contactId,
        UUID companyId,
        UUID dealId,
        String touchType,
        BigDecimal attributedWeight
    ) {}

    public record CampaignMetricsResponse(
        MarketingCampaign campaign,
        long memberCount,
        long leadsCount,
        long contactsCount,
        long dealsCount,
        BigDecimal pipelineValue,
        BigDecimal wonRevenue,
        Double roiPercent
    ) {}

    public record EmailTemplateRequest(
        String name,
        String category,
        String subjectLine,
        String previewText,
        String bodyHtml,
        String bodyText
    ) {}

    public record EmailCampaignRequest(
        UUID campaignId,
        UUID segmentId,
        UUID templateId,
        String name,
        String subjectLine,
        String fromName,
        String fromEmail,
        String replyTo,
        String bodyHtml,
        Instant scheduledAt
    ) {}

    public record SmsCampaignRequest(
        UUID campaignId,
        UUID segmentId,
        String name,
        String messageBody,
        String senderId,
        Instant scheduledAt
    ) {}

    public record AdCampaignRequest(
        UUID campaignId,
        String platform,
        String externalAccountId,
        String name,
        String status,
        String dataSource,
        BigDecimal budget,
        BigDecimal spend,
        Long impressions,
        Long clicks,
        Integer conversions,
        String utmCampaign,
        LocalDate startDate,
        LocalDate endDate
    ) {}

    public record AeoTopicRequest(
        UUID campaignId,
        String topicPrompt,
        String targetBrand,
        String competitors,
        String targetUrl
    ) {}

    public record SeoItemRequest(
        UUID campaignId,
        String itemType,
        String keywordOrUrl,
        String pageTitle,
        String metaDescription,
        String targetKeyword,
        String intentType,
        Integer searchVolumeEst,
        Integer difficultyEst,
        String status
    ) {}

    public record EventRequest(
        UUID campaignId,
        String title,
        String eventType,
        String status,
        Instant startsAt,
        Instant endsAt,
        String locationOrUrl,
        Integer capacity,
        String description
    ) {}

    public record EventRegistrationRequest(
        String attendeeName,
        String attendeeEmail,
        String companyName,
        String status
    ) {}

    public record CtaRequest(
        UUID campaignId,
        String name,
        String ctaType,
        String headline,
        String buttonText,
        String destinationUrl,
        String embedSlug,
        String captureFieldsJson,
        String status
    ) {}

    public record CtaSubmitRequest(
        String firstName,
        String lastName,
        String email,
        String phone,
        String companyName,
        String jobTitle,
        Boolean marketingConsent
    ) {}

    public record CtaSubmitResponse(
        boolean duplicateDetected,
        UUID leadId,
        UUID campaignId,
        String message
    ) {}

    public record BuyerIntentRequest(
        UUID companyId,
        UUID contactId,
        UUID leadId,
        UUID campaignId,
        String signalType,
        String signalSource,
        String category,
        Integer strengthScore,
        String summary
    ) {}

    public record AccountIntentSummary(
        UUID companyId,
        String companyName,
        String industry,
        int signalCount,
        int maxStrength,
        int avgStrength,
        String topCategory,
        Instant lastSignalAt
    ) {}

    public record LeadScoringRuleRequest(
        String name,
        String category,
        String conditionField,
        String operator,
        String conditionValue,
        Integer points,
        Boolean active
    ) {}

    public record LeadScoreRecalcResponse(
        int evaluatedLeads,
        int updatedLeads,
        List<MarketingLeadScoreHistory> recentHistory
    ) {}

    public record MarketingAnalyticsResponse(
        long totalCampaigns,
        long activeCampaigns,
        BigDecimal totalBudget,
        BigDecimal totalSpend,
        long attributedLeads,
        long influencedDeals,
        BigDecimal pipelineInfluenced,
        BigDecimal wonRevenueAttributed,
        Double estimatedRoiPercent,
        long totalEmailSent,
        long totalEmailSuppressed,
        long totalSmsSent,
        long totalAdConversions,
        long totalEventRegistrations,
        long totalCtaSubmissions,
        long highIntentSignals,
        Map<String, Long> campaignsByChannel,
        Map<String, Long> leadsBySource,
        List<CampaignMetricsResponse> campaignBreakdown,
        String attributionModelNote
    ) {}
}
