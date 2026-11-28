package com.forza.crm.marketing;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import com.forza.crm.marketing.MarketingDtos.IntegrationStatusResponse;
import com.forza.crm.marketing.MarketingDtos.UpdateIntegrationRequest;
import com.forza.crm.security.TenantContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MarketingIntegrationService {
    private record ProviderSpec(String key, String category, String displayName, String defaultConfig) {}

    private static final List<ProviderSpec> DEFAULT_PROVIDERS = List.of(
        new ProviderSpec("SMTP_EMAIL", "EMAIL", "SMTP Email Delivery", "{\"fromName\":\"FORZA Marketing\",\"fromEmail\":\"marketing@forza-crm.local\"}"),
        new ProviderSpec("TWILIO_SMS", "SMS", "Twilio Programmable SMS", "{\"senderId\":\"FORZA\"}"),
        new ProviderSpec("GOOGLE_ADS", "ADS", "Google Ads", "{\"accountId\":\"\"}"),
        new ProviderSpec("META_ADS", "ADS", "Meta Ads", "{\"accountId\":\"\"}"),
        new ProviderSpec("LINKEDIN_ADS", "ADS", "LinkedIn Campaign Manager", "{\"accountId\":\"\"}"),
        new ProviderSpec("GOOGLE_SEARCH_CONSOLE", "SEO", "Google Search Console", "{\"siteUrl\":\"\"}"),
        new ProviderSpec("AEO_MONITOR", "AEO", "AI Answer Engine Monitor", "{\"engines\":\"Gemini, ChatGPT, Perplexity\"}"),
        new ProviderSpec("CALENDAR_SYNC", "EVENTS", "Calendar & Webinar Provider", "{\"provider\":\"ICS / Webhook\"}")
    );

    private final MarketingIntegrationRepository integrations;
    private final Environment env;
    private final boolean smtpConfigured;
    private final String smtpHost;
    private final String aiApiKey;

    public MarketingIntegrationService(
        MarketingIntegrationRepository integrations,
        Environment env,
        @Value("${app.auth.smtp-configured:false}") boolean smtpConfigured,
        @Value("${spring.mail.host:}") String smtpHost,
        @Value("${app.ai.api-key:}") String aiApiKey
    ) {
        this.integrations = integrations;
        this.env = env;
        this.smtpConfigured = smtpConfigured;
        this.smtpHost = smtpHost;
        this.aiApiKey = aiApiKey;
    }

    public boolean isEmailDeliveryReady() {
        return smtpConfigured && smtpHost != null && !smtpHost.isBlank();
    }

    public boolean isSmsDeliveryReady() {
        String sid = env.getProperty("TWILIO_ACCOUNT_SID", "");
        String token = env.getProperty("TWILIO_AUTH_TOKEN", "");
        String from = env.getProperty("TWILIO_FROM_NUMBER", "");
        return !sid.isBlank() && !token.isBlank() && !from.isBlank();
    }

    public String getTwilioSid() { return env.getProperty("TWILIO_ACCOUNT_SID", ""); }
    public String getTwilioToken() { return env.getProperty("TWILIO_AUTH_TOKEN", ""); }
    public String getTwilioFrom() { return env.getProperty("TWILIO_FROM_NUMBER", ""); }

    @Transactional
    public List<IntegrationStatusResponse> listAndSync(TenantContext tenant) {
        UUID orgId = tenant.organizationId();
        List<MarketingIntegration> existing = integrations.findByOrganizationIdOrderByCategoryAscDisplayNameAsc(orgId);
        Map<String, MarketingIntegration> byKey = new java.util.LinkedHashMap<>();
        for (MarketingIntegration item : existing) {
            byKey.put(item.getProviderKey(), item);
        }

        List<IntegrationStatusResponse> result = new ArrayList<>();
        for (ProviderSpec spec : DEFAULT_PROVIDERS) {
            boolean hasCreds = checkCredentials(spec.key());
            String status = hasCreds ? "CONNECTED" : "NOT_CONFIGURED";
            String msg = buildStatusMessage(spec.key(), hasCreds);
            MarketingIntegration entity = byKey.get(spec.key());
            if (entity == null) {
                entity = integrations.save(new MarketingIntegration(
                    UUID.randomUUID(), orgId, spec.key(), spec.category(), spec.displayName(),
                    status, spec.defaultConfig(), hasCreds, msg
                ));
            } else {
                entity.updateConfig(status, entity.getConfigJson(), hasCreds, msg);
                entity = integrations.save(entity);
            }
            result.add(toResponse(entity));
        }
        return result;
    }

    @Transactional
    public IntegrationStatusResponse updateConfig(TenantContext tenant, UpdateIntegrationRequest req) {
        listAndSync(tenant);
        MarketingIntegration entity = integrations.findByOrganizationIdAndProviderKey(tenant.organizationId(), req.providerKey())
            .orElseThrow(() -> new IllegalArgumentException("Unknown integration provider: " + req.providerKey()));
        boolean hasCreds = checkCredentials(entity.getProviderKey());
        String status = hasCreds ? "CONNECTED" : "NOT_CONFIGURED";
        String msg = buildStatusMessage(entity.getProviderKey(), hasCreds);
        entity.updateConfig(
            status,
            req.configJson() != null && !req.configJson().isBlank() ? req.configJson() : entity.getConfigJson(),
            hasCreds,
            msg
        );
        return toResponse(integrations.save(entity));
    }

    private boolean checkCredentials(String providerKey) {
        return switch (providerKey) {
            case "SMTP_EMAIL" -> isEmailDeliveryReady();
            case "TWILIO_SMS" -> isSmsDeliveryReady();
            case "GOOGLE_ADS" -> !env.getProperty("GOOGLE_ADS_DEVELOPER_TOKEN", "").isBlank();
            case "META_ADS" -> !env.getProperty("META_ADS_ACCESS_TOKEN", "").isBlank();
            case "LINKEDIN_ADS" -> !env.getProperty("LINKEDIN_ADS_ACCESS_TOKEN", "").isBlank();
            case "GOOGLE_SEARCH_CONSOLE" -> !env.getProperty("GSC_ACCESS_TOKEN", "").isBlank();
            case "AEO_MONITOR" -> aiApiKey != null && !aiApiKey.isBlank();
            case "CALENDAR_SYNC" -> !env.getProperty("CALENDAR_WEBHOOK_URL", "").isBlank();
            default -> false;
        };
    }

    private String buildStatusMessage(String providerKey, boolean hasCreds) {
        if (hasCreds) {
            return "Credentials detected via environment configuration. Live integration active.";
        }
        return switch (providerKey) {
            case "SMTP_EMAIL" -> "Not configured. Set SMTP_HOST, SMTP_USERNAME, SMTP_PASSWORD and SMTP_CONFIGURED=true to send live emails.";
            case "TWILIO_SMS" -> "Not configured. Set TWILIO_ACCOUNT_SID, TWILIO_AUTH_TOKEN, and TWILIO_FROM_NUMBER to send live SMS.";
            case "GOOGLE_ADS" -> "Not configured. Set GOOGLE_ADS_DEVELOPER_TOKEN & OAuth credentials to sync live ad spend.";
            case "META_ADS" -> "Not configured. Set META_ADS_ACCESS_TOKEN to sync Meta Ads metrics.";
            case "LINKEDIN_ADS" -> "Not configured. Set LINKEDIN_ADS_ACCESS_TOKEN to sync LinkedIn Ads.";
            case "GOOGLE_SEARCH_CONSOLE" -> "Not configured. Set GSC_ACCESS_TOKEN to pull verified Search Console impressions & clicks.";
            case "AEO_MONITOR" -> "AI provider key not set (AI_API_KEY). Content readiness audits run locally without external AI citations.";
            case "CALENDAR_SYNC" -> "Optional webhook not set (CALENDAR_WEBHOOK_URL). Built-in CRM event registration & ICS export remain active.";
            default -> "Not configured.";
        };
    }

    private IntegrationStatusResponse toResponse(MarketingIntegration e) {
        return new IntegrationStatusResponse(
            e.getProviderKey(), e.getCategory(), e.getDisplayName(), e.getStatus(),
            e.isHasCredentials(), e.getConfigJson(), e.getStatusMessage(), e.getLastCheckedAt()
        );
    }
}
