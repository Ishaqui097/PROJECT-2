package com.forza.crm.marketing;

import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import com.forza.crm.marketing.MarketingDtos.AdCampaignRequest;
import com.forza.crm.marketing.MarketingDtos.EmailCampaignRequest;
import com.forza.crm.marketing.MarketingDtos.EmailTemplateRequest;
import com.forza.crm.marketing.MarketingDtos.SegmentEvaluationResponse;
import com.forza.crm.marketing.MarketingDtos.SegmentMemberPreview;
import com.forza.crm.marketing.MarketingDtos.SmsCampaignRequest;
import com.forza.crm.security.TenantContext;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class MarketingChannelService {
    private final MarketingEmailTemplateRepository emailTemplates;
    private final MarketingEmailCampaignRepository emailCampaigns;
    private final MarketingEmailDeliveryRepository emailDeliveries;
    private final MarketingSmsCampaignRepository smsCampaigns;
    private final MarketingSmsDeliveryRepository smsDeliveries;
    private final MarketingAdCampaignRepository adCampaigns;
    private final MarketingAudienceService audienceService;
    private final MarketingIntegrationService integrationService;
    private final ObjectProvider<JavaMailSender> mailSenderProvider;

    public MarketingChannelService(
        MarketingEmailTemplateRepository emailTemplates,
        MarketingEmailCampaignRepository emailCampaigns,
        MarketingEmailDeliveryRepository emailDeliveries,
        MarketingSmsCampaignRepository smsCampaigns,
        MarketingSmsDeliveryRepository smsDeliveries,
        MarketingAdCampaignRepository adCampaigns,
        MarketingAudienceService audienceService,
        MarketingIntegrationService integrationService,
        ObjectProvider<JavaMailSender> mailSenderProvider
    ) {
        this.emailTemplates = emailTemplates;
        this.emailCampaigns = emailCampaigns;
        this.emailDeliveries = emailDeliveries;
        this.smsCampaigns = smsCampaigns;
        this.smsDeliveries = smsDeliveries;
        this.adCampaigns = adCampaigns;
        this.audienceService = audienceService;
        this.integrationService = integrationService;
        this.mailSenderProvider = mailSenderProvider;
    }

    @Transactional(readOnly = true)
    public List<MarketingEmailTemplate> listEmailTemplates(TenantContext tenant) {
        return emailTemplates.findByOrganizationIdOrderByUpdatedAtDesc(tenant.organizationId());
    }

    @Transactional
    public MarketingEmailTemplate createEmailTemplate(TenantContext tenant, EmailTemplateRequest req) {
        if (req.name() == null || req.name().isBlank() || req.subjectLine() == null || req.subjectLine().isBlank() || req.bodyHtml() == null || req.bodyHtml().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Template name, subject line, and HTML body are required.");
        }
        return emailTemplates.save(new MarketingEmailTemplate(
            UUID.randomUUID(), tenant.organizationId(), req.name().trim(),
            req.category() != null ? req.category().trim().toUpperCase(Locale.ROOT) : "NURTURE",
            req.subjectLine().trim(), req.previewText(), req.bodyHtml(), req.bodyText()
        ));
    }

    @Transactional
    public void deleteEmailTemplate(TenantContext tenant, UUID id) {
        MarketingEmailTemplate tpl = emailTemplates.findByIdAndOrganizationId(id, tenant.organizationId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Email template not found."));
        emailTemplates.delete(tpl);
    }

    @Transactional(readOnly = true)
    public List<MarketingEmailCampaign> listEmailCampaigns(TenantContext tenant) {
        return emailCampaigns.findByOrganizationIdOrderByUpdatedAtDesc(tenant.organizationId());
    }

    @Transactional
    public MarketingEmailCampaign createEmailCampaign(TenantContext tenant, EmailCampaignRequest req) {
        if (req.name() == null || req.name().isBlank() || req.subjectLine() == null || req.subjectLine().isBlank()
            || req.fromEmail() == null || req.fromEmail().isBlank() || req.bodyHtml() == null || req.bodyHtml().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Campaign name, subject, from email, and HTML body are required.");
        }
        String status = req.scheduledAt() != null ? "SCHEDULED" : "DRAFT";
        return emailCampaigns.save(new MarketingEmailCampaign(
            UUID.randomUUID(), tenant.organizationId(), req.campaignId(), req.segmentId(), req.templateId(),
            req.name().trim(), req.subjectLine().trim(),
            req.fromName() != null && !req.fromName().isBlank() ? req.fromName().trim() : "FORZA Marketing",
            req.fromEmail().trim(), req.replyTo(), req.bodyHtml(), status, req.scheduledAt()
        ));
    }

    @Transactional
    public MarketingEmailCampaign sendEmailCampaign(TenantContext tenant, UUID id) {
        MarketingEmailCampaign ec = emailCampaigns.findByIdAndOrganizationId(id, tenant.organizationId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Email campaign not found."));
        if (ec.getSegmentId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select an audience segment before sending.");
        }
        SegmentEvaluationResponse eval = audienceService.evaluateSegment(tenant, ec.getSegmentId());
        List<SegmentMemberPreview> members = eval.members().stream()
            .filter(m -> m.email() != null && !m.email().isBlank())
            .toList();

        if (members.isEmpty()) {
            ec.recordSendResult("FAILED", 0, 0, 0, 0, "Selected segment has no members with an email address.");
            return emailCampaigns.save(ec);
        }

        if (!integrationService.isEmailDeliveryReady()) {
            ec.recordSendResult(
                "BLOCKED_NO_PROVIDER",
                members.size(),
                0,
                0,
                (int) members.stream().filter(m -> m.suppressed() || !m.emailOptedIn()).count(),
                "SMTP email provider is not configured. Configure SMTP_HOST, SMTP_USERNAME, SMTP_PASSWORD, and SMTP_CONFIGURED=true to send live emails."
            );
            return emailCampaigns.save(ec);
        }

        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender == null) {
            ec.recordSendResult("BLOCKED_NO_PROVIDER", members.size(), 0, 0, 0, "JavaMailSender bean is unavailable.");
            return emailCampaigns.save(ec);
        }

        int sent = 0;
        int failed = 0;
        int suppressed = 0;
        for (SegmentMemberPreview member : members) {
            if (member.suppressed() || !member.emailOptedIn()) {
                suppressed++;
                emailDeliveries.save(new MarketingEmailDelivery(
                    UUID.randomUUID(), tenant.organizationId(), ec.getId(), member.email(), member.fullName(),
                    "CONTACT".equals(member.entityType()) ? member.id() : null,
                    "LEAD".equals(member.entityType()) ? member.id() : null,
                    "SKIPPED_SUPPRESSED", "Recipient opted out or on suppression list.", null
                ));
                continue;
            }
            try {
                MimeMessage message = mailSender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(message, StandardCharsets.UTF_8.name());
                helper.setFrom(ec.getFromEmail(), ec.getFromName());
                helper.setTo(member.email());
                if (ec.getReplyTo() != null && !ec.getReplyTo().isBlank()) {
                    helper.setReplyTo(ec.getReplyTo());
                }
                helper.setSubject(personalize(ec.getSubjectLine(), member));
                helper.setText(personalize(ec.getBodyHtml(), member), true);
                mailSender.send(message);
                sent++;
                emailDeliveries.save(new MarketingEmailDelivery(
                    UUID.randomUUID(), tenant.organizationId(), ec.getId(), member.email(), member.fullName(),
                    "CONTACT".equals(member.entityType()) ? member.id() : null,
                    "LEAD".equals(member.entityType()) ? member.id() : null,
                    "SENT", null, Instant.now()
                ));
            } catch (Exception ex) {
                failed++;
                emailDeliveries.save(new MarketingEmailDelivery(
                    UUID.randomUUID(), tenant.organizationId(), ec.getId(), member.email(), member.fullName(),
                    "CONTACT".equals(member.entityType()) ? member.id() : null,
                    "LEAD".equals(member.entityType()) ? member.id() : null,
                    "FAILED", ex.getMessage(), null
                ));
            }
        }
        String finalStatus = sent > 0 ? "SENT" : (failed > 0 ? "FAILED" : "SENT");
        ec.recordSendResult(finalStatus, members.size(), sent, failed, suppressed, failed > 0 ? "Some deliveries failed." : null);
        return emailCampaigns.save(ec);
    }

    @Transactional(readOnly = true)
    public List<MarketingEmailDelivery> listEmailDeliveries(TenantContext tenant, UUID emailCampaignId) {
        return emailDeliveries.findByOrganizationIdAndEmailCampaignIdOrderByCreatedAtDesc(tenant.organizationId(), emailCampaignId);
    }

    @Transactional(readOnly = true)
    public List<MarketingSmsCampaign> listSmsCampaigns(TenantContext tenant) {
        return smsCampaigns.findByOrganizationIdOrderByUpdatedAtDesc(tenant.organizationId());
    }

    @Transactional
    public MarketingSmsCampaign createSmsCampaign(TenantContext tenant, SmsCampaignRequest req) {
        if (req.name() == null || req.name().isBlank() || req.messageBody() == null || req.messageBody().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "SMS campaign name and message body are required.");
        }
        String status = req.scheduledAt() != null ? "SCHEDULED" : "DRAFT";
        return smsCampaigns.save(new MarketingSmsCampaign(
            UUID.randomUUID(), tenant.organizationId(), req.campaignId(), req.segmentId(),
            req.name().trim(), req.messageBody().trim(), req.senderId(), status, req.scheduledAt()
        ));
    }

    @Transactional
    public MarketingSmsCampaign sendSmsCampaign(TenantContext tenant, UUID id) {
        MarketingSmsCampaign sc = smsCampaigns.findByIdAndOrganizationId(id, tenant.organizationId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "SMS campaign not found."));
        if (sc.getSegmentId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select an audience segment before sending SMS.");
        }
        SegmentEvaluationResponse eval = audienceService.evaluateSegment(tenant, sc.getSegmentId());
        List<SegmentMemberPreview> members = eval.members().stream()
            .filter(m -> m.phone() != null && !m.phone().isBlank())
            .toList();
        if (members.isEmpty()) {
            sc.recordSendResult("FAILED", 0, 0, 0, 0, "Selected segment has no members with a phone number.");
            return smsCampaigns.save(sc);
        }
        if (!integrationService.isSmsDeliveryReady()) {
            sc.recordSendResult(
                "BLOCKED_NO_PROVIDER",
                members.size(),
                0,
                0,
                (int) members.stream().filter(m -> m.suppressed() || !m.smsOptedIn()).count(),
                "SMS provider (Twilio) is not configured. Set TWILIO_ACCOUNT_SID, TWILIO_AUTH_TOKEN, and TWILIO_FROM_NUMBER to send live SMS."
            );
            return smsCampaigns.save(sc);
        }

        HttpClient client = HttpClient.newHttpClient();
        String sid = integrationService.getTwilioSid();
        String auth = Base64.getEncoder().encodeToString((sid + ":" + integrationService.getTwilioToken()).getBytes(StandardCharsets.UTF_8));
        String from = integrationService.getTwilioFrom();

        int sent = 0;
        int failed = 0;
        int optedOut = 0;
        for (SegmentMemberPreview member : members) {
            if (member.suppressed() || !member.smsOptedIn()) {
                optedOut++;
                smsDeliveries.save(new MarketingSmsDelivery(
                    UUID.randomUUID(), tenant.organizationId(), sc.getId(), member.phone(), member.fullName(),
                    "CONTACT".equals(member.entityType()) ? member.id() : null,
                    "LEAD".equals(member.entityType()) ? member.id() : null,
                    "SKIPPED_OPT_OUT", "Recipient opted out of SMS.", null
                ));
                continue;
            }
            try {
                String body = "To=" + URLEncoder.encode(member.phone(), StandardCharsets.UTF_8)
                    + "&From=" + URLEncoder.encode(from, StandardCharsets.UTF_8)
                    + "&Body=" + URLEncoder.encode(personalize(sc.getMessageBody(), member), StandardCharsets.UTF_8);
                HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.twilio.com/2010-04-01/Accounts/" + sid + "/Messages.json"))
                    .header("Authorization", "Basic " + auth)
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
                HttpResponse<String> resp = client.send(request, HttpResponse.BodyHandlers.ofString());
                if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
                    sent++;
                    smsDeliveries.save(new MarketingSmsDelivery(
                        UUID.randomUUID(), tenant.organizationId(), sc.getId(), member.phone(), member.fullName(),
                        "CONTACT".equals(member.entityType()) ? member.id() : null,
                        "LEAD".equals(member.entityType()) ? member.id() : null,
                        "SENT", null, Instant.now()
                    ));
                } else {
                    failed++;
                    smsDeliveries.save(new MarketingSmsDelivery(
                        UUID.randomUUID(), tenant.organizationId(), sc.getId(), member.phone(), member.fullName(),
                        "CONTACT".equals(member.entityType()) ? member.id() : null,
                        "LEAD".equals(member.entityType()) ? member.id() : null,
                        "FAILED", "Twilio HTTP " + resp.statusCode(), null
                    ));
                }
            } catch (Exception ex) {
                failed++;
                smsDeliveries.save(new MarketingSmsDelivery(
                    UUID.randomUUID(), tenant.organizationId(), sc.getId(), member.phone(), member.fullName(),
                    "CONTACT".equals(member.entityType()) ? member.id() : null,
                    "LEAD".equals(member.entityType()) ? member.id() : null,
                    "FAILED", ex.getMessage(), null
                ));
            }
        }
        sc.recordSendResult(sent > 0 ? "SENT" : "FAILED", members.size(), sent, failed, optedOut, failed > 0 ? "One or more SMS deliveries failed." : null);
        return smsCampaigns.save(sc);
    }

    @Transactional(readOnly = true)
    public List<MarketingAdCampaign> listAdCampaigns(TenantContext tenant) {
        return adCampaigns.findByOrganizationIdOrderByUpdatedAtDesc(tenant.organizationId());
    }

    @Transactional
    public MarketingAdCampaign createAdCampaign(TenantContext tenant, AdCampaignRequest req) {
        if (req.name() == null || req.name().isBlank() || req.platform() == null || req.platform().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ad campaign name and platform are required.");
        }
        return adCampaigns.save(new MarketingAdCampaign(
            UUID.randomUUID(),
            tenant.organizationId(),
            req.campaignId(),
            req.platform().trim().toUpperCase(Locale.ROOT),
            req.externalAccountId(),
            req.name().trim(),
            req.status() != null ? req.status().trim().toUpperCase(Locale.ROOT) : "PLANNED",
            req.dataSource() != null ? req.dataSource().trim().toUpperCase(Locale.ROOT) : "MANUAL_ESTIMATE",
            req.budget() != null ? req.budget() : BigDecimal.ZERO,
            req.spend() != null ? req.spend() : BigDecimal.ZERO,
            req.impressions() != null ? req.impressions() : 0L,
            req.clicks() != null ? req.clicks() : 0L,
            req.conversions() != null ? req.conversions() : 0,
            req.utmCampaign(),
            req.startDate(),
            req.endDate()
        ));
    }

    @Transactional
    public void deleteAdCampaign(TenantContext tenant, UUID id) {
        MarketingAdCampaign ad = adCampaigns.findByIdAndOrganizationId(id, tenant.organizationId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ad campaign not found."));
        adCampaigns.delete(ad);
    }

    private String personalize(String template, SegmentMemberPreview member) {
        String full = member.fullName() != null ? member.fullName() : "";
        String[] parts = full.split("\\s+", 2);
        String first = parts.length > 0 ? parts[0] : "";
        String last = parts.length > 1 ? parts[1] : "";
        String company = member.companyName() != null ? member.companyName() : "your team";
        return template
            .replace("{{firstName}}", first)
            .replace("{{lastName}}", last)
            .replace("{{fullName}}", full)
            .replace("{{companyName}}", company);
    }
}
