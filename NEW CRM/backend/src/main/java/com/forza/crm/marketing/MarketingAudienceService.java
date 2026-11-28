package com.forza.crm.marketing;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.forza.crm.contact.Contact;
import com.forza.crm.contact.ContactRepository;
import com.forza.crm.lead.Lead;
import com.forza.crm.lead.LeadPriority;
import com.forza.crm.lead.LeadRepository;
import com.forza.crm.lead.LeadStatus;
import com.forza.crm.marketing.MarketingDtos.AudienceImportRequest;
import com.forza.crm.marketing.MarketingDtos.AudienceImportResponse;
import com.forza.crm.marketing.MarketingDtos.ConsentRequest;
import com.forza.crm.marketing.MarketingDtos.SegmentEvaluationResponse;
import com.forza.crm.marketing.MarketingDtos.SegmentMemberPreview;
import com.forza.crm.marketing.MarketingDtos.SegmentRequest;
import com.forza.crm.security.TenantContext;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class MarketingAudienceService {
    private final MarketingSegmentRepository segments;
    private final MarketingConsentPreferenceRepository consents;
    private final ContactRepository contacts;
    private final LeadRepository leads;
    private final MarketingCampaignMemberRepository campaignMembers;
    private final ObjectMapper objectMapper;

    public MarketingAudienceService(
        MarketingSegmentRepository segments,
        MarketingConsentPreferenceRepository consents,
        ContactRepository contacts,
        LeadRepository leads,
        MarketingCampaignMemberRepository campaignMembers,
        ObjectMapper objectMapper
    ) {
        this.segments = segments;
        this.consents = consents;
        this.contacts = contacts;
        this.leads = leads;
        this.campaignMembers = campaignMembers;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public List<MarketingSegment> listSegments(TenantContext tenant) {
        return segments.findByOrganizationIdOrderByUpdatedAtDesc(tenant.organizationId());
    }

    @Transactional
    public MarketingSegment createSegment(TenantContext tenant, SegmentRequest req) {
        if (req.name() == null || req.name().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Segment name is required.");
        }
        String target = req.targetEntity() != null ? req.targetEntity().trim().toUpperCase(Locale.ROOT) : "ALL";
        String criteria = req.criteriaJson() != null && !req.criteriaJson().isBlank() ? req.criteriaJson().trim() : "{}";
        MarketingSegment segment = new MarketingSegment(
            UUID.randomUUID(),
            tenant.organizationId(),
            req.name().trim(),
            req.description(),
            target,
            criteria,
            req.isDynamic() == null || req.isDynamic(),
            0,
            null
        );
        List<SegmentMemberPreview> members = evaluateMembers(tenant.organizationId(), segment);
        segment.recordEvaluation(members.size());
        return segments.save(segment);
    }

    @Transactional
    public MarketingSegment updateSegment(TenantContext tenant, UUID id, SegmentRequest req) {
        MarketingSegment segment = segments.findByIdAndOrganizationId(id, tenant.organizationId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Segment not found."));
        segment.update(
            req.name() != null && !req.name().isBlank() ? req.name().trim() : segment.getName(),
            req.description(),
            req.targetEntity() != null ? req.targetEntity().trim().toUpperCase(Locale.ROOT) : segment.getTargetEntity(),
            req.criteriaJson() != null && !req.criteriaJson().isBlank() ? req.criteriaJson().trim() : segment.getCriteriaJson(),
            req.isDynamic() == null ? segment.isDynamic() : req.isDynamic()
        );
        List<SegmentMemberPreview> members = evaluateMembers(tenant.organizationId(), segment);
        segment.recordEvaluation(members.size());
        return segments.save(segment);
    }

    @Transactional
    public void deleteSegment(TenantContext tenant, UUID id) {
        MarketingSegment segment = segments.findByIdAndOrganizationId(id, tenant.organizationId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Segment not found."));
        segments.delete(segment);
    }

    @Transactional
    public SegmentEvaluationResponse evaluateSegment(TenantContext tenant, UUID id) {
        MarketingSegment segment = segments.findByIdAndOrganizationId(id, tenant.organizationId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Segment not found."));
        List<SegmentMemberPreview> members = evaluateMembers(tenant.organizationId(), segment);
        segment.recordEvaluation(members.size());
        segments.save(segment);
        int emailEligible = (int) members.stream().filter(m -> m.email() != null && !m.email().isBlank() && m.emailOptedIn() && !m.suppressed()).count();
        int smsEligible = (int) members.stream().filter(m -> m.phone() != null && !m.phone().isBlank() && m.smsOptedIn() && !m.suppressed()).count();
        return new SegmentEvaluationResponse(segment, members.size(), emailEligible, smsEligible, members);
    }

    public List<SegmentMemberPreview> evaluateMembers(UUID orgId, MarketingSegment segment) {
        Map<String, Object> criteria = parseCriteria(segment.getCriteriaJson());
        String query = stringVal(criteria.get("search"));
        String statusFilter = stringVal(criteria.get("status"));
        String sourceFilter = stringVal(criteria.get("source"));
        Integer minScore = intVal(criteria.get("minScore"));
        Integer maxScore = intVal(criteria.get("maxScore"));
        Boolean emailOnly = boolVal(criteria.get("requireEmail"));

        Map<String, MarketingConsentPreference> consentByEmail = new LinkedHashMap<>();
        for (MarketingConsentPreference pref : consents.findByOrganizationIdOrderByUpdatedAtDesc(orgId)) {
            if (pref.getEmail() != null && !pref.getEmail().isBlank()) {
                consentByEmail.putIfAbsent(pref.getEmail().toLowerCase(Locale.ROOT), pref);
            }
        }

        List<SegmentMemberPreview> results = new ArrayList<>();
        String target = segment.getTargetEntity();

        if ("ALL".equals(target) || "LEADS".equals(target)) {
            List<Lead> orgLeads = leads.search(orgId, query, null, null, null, PageRequest.of(0, 500)).getContent();
            for (Lead lead : orgLeads) {
                if (statusFilter != null && !lead.getStatus().name().equalsIgnoreCase(statusFilter)) continue;
                if (sourceFilter != null && (lead.getSource() == null || !lead.getSource().toLowerCase(Locale.ROOT).contains(sourceFilter.toLowerCase(Locale.ROOT)))) continue;
                if (minScore != null && lead.getScore() < minScore) continue;
                if (maxScore != null && lead.getScore() > maxScore) continue;
                if (Boolean.TRUE.equals(emailOnly) && (lead.getEmail() == null || lead.getEmail().isBlank())) continue;
                MarketingConsentPreference pref = lead.getEmail() != null ? consentByEmail.get(lead.getEmail().toLowerCase(Locale.ROOT)) : null;
                results.add(new SegmentMemberPreview(
                    lead.getId(),
                    "LEAD",
                    lead.getFirstName() + " " + lead.getLastName(),
                    lead.getEmail(),
                    lead.getPhone(),
                    lead.getCompanyName() != null ? lead.getCompanyName() : (lead.getCompany() != null ? lead.getCompany().getName() : null),
                    lead.getStatus().name(),
                    lead.getScore(),
                    pref == null || pref.isEmailOptedIn(),
                    pref == null || pref.isSmsOptedIn(),
                    pref != null && pref.isSuppressed()
                ));
            }
        }

        if ("ALL".equals(target) || "CONTACTS".equals(target)) {
            List<Contact> orgContacts = contacts.search(orgId, query, null, null, PageRequest.of(0, 500)).getContent();
            for (Contact contact : orgContacts) {
                if (statusFilter != null && !contact.getStatus().name().equalsIgnoreCase(statusFilter)) continue;
                if (Boolean.TRUE.equals(emailOnly) && (contact.getEmail() == null || contact.getEmail().isBlank())) continue;
                MarketingConsentPreference pref = contact.getEmail() != null ? consentByEmail.get(contact.getEmail().toLowerCase(Locale.ROOT)) : null;
                results.add(new SegmentMemberPreview(
                    contact.getId(),
                    "CONTACT",
                    contact.getFirstName() + " " + contact.getLastName(),
                    contact.getEmail(),
                    contact.getPhone(),
                    contact.getCompany() != null ? contact.getCompany().getName() : null,
                    contact.getStatus().name(),
                    null,
                    pref == null || pref.isEmailOptedIn(),
                    pref == null || pref.isSmsOptedIn(),
                    pref != null && pref.isSuppressed()
                ));
            }
        }
        return results;
    }

    @Transactional(readOnly = true)
    public byte[] exportSegmentCsv(TenantContext tenant, UUID id) {
        SegmentEvaluationResponse eval = evaluateSegment(tenant, id);
        StringBuilder csv = new StringBuilder("EntityType,Name,Email,Phone,Company,Status,Score,EmailOptedIn,SmsOptedIn,Suppressed\n");
        for (SegmentMemberPreview m : eval.members()) {
            csv.append(escapeCsv(m.entityType())).append(',')
                .append(escapeCsv(m.fullName())).append(',')
                .append(escapeCsv(m.email())).append(',')
                .append(escapeCsv(m.phone())).append(',')
                .append(escapeCsv(m.companyName())).append(',')
                .append(escapeCsv(m.status())).append(',')
                .append(m.score() != null ? m.score() : "").append(',')
                .append(m.emailOptedIn()).append(',')
                .append(m.smsOptedIn()).append(',')
                .append(m.suppressed()).append('\n');
        }
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    @Transactional
    public AudienceImportResponse importAudienceCsv(TenantContext tenant, AudienceImportRequest req) {
        if (req.csvContent() == null || req.csvContent().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "CSV content is required.");
        }
        UUID orgId = tenant.organizationId();
        String[] lines = req.csvContent().split("\\r?\\n");
        int processed = 0;
        int created = 0;
        int skippedDuplicates = 0;
        int errors = 0;
        List<String> messages = new ArrayList<>();
        String source = req.defaultSource() != null && !req.defaultSource().isBlank() ? req.defaultSource().trim() : "Marketing Import";

        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isBlank()) continue;
            if (i == 0 && line.toLowerCase(Locale.ROOT).contains("email")) continue;
            processed++;
            String[] cols = line.split(",", -1);
            if (cols.length < 3) {
                errors++;
                messages.add("Line " + (i + 1) + ": expected firstName,lastName,email[,phone,company,jobTitle]");
                continue;
            }
            String firstName = cols[0].trim();
            String lastName = cols[1].trim();
            String email = cols[2].trim();
            String phone = cols.length > 3 ? cols[3].trim() : null;
            String companyName = cols.length > 4 ? cols[4].trim() : null;
            String jobTitle = cols.length > 5 ? cols[5].trim() : null;

            if (firstName.isBlank() || lastName.isBlank() || email.isBlank() || !email.contains("@")) {
                errors++;
                messages.add("Line " + (i + 1) + ": invalid name or email.");
                continue;
            }
            if (leads.existsByOrganizationIdAndEmailIgnoreCase(orgId, email) || contacts.existsByOrganizationIdAndEmailIgnoreCase(orgId, email)) {
                skippedDuplicates++;
                continue;
            }
            Lead lead = leads.save(new Lead(
                UUID.randomUUID(), orgId, null, firstName, lastName, email,
                phone != null && !phone.isBlank() ? phone : null,
                jobTitle != null && !jobTitle.isBlank() ? jobTitle : null,
                companyName != null && !companyName.isBlank() ? companyName : null,
                source, LeadStatus.NEW, LeadPriority.MEDIUM, 25,
                "Imported via Marketing Audience Import", tenant.subject()
            ));
            created++;
            if (req.campaignId() != null) {
                campaignMembers.save(new MarketingCampaignMember(
                    UUID.randomUUID(), orgId, req.campaignId(), lead.getId(), null, null, null,
                    "FIRST_TOUCH", java.math.BigDecimal.ONE
                ));
            }
        }
        return new AudienceImportResponse(processed, created, skippedDuplicates, errors, messages);
    }

    @Transactional(readOnly = true)
    public List<MarketingConsentPreference> listConsents(TenantContext tenant) {
        return consents.findByOrganizationIdOrderByUpdatedAtDesc(tenant.organizationId());
    }

    @Transactional
    public MarketingConsentPreference upsertConsent(TenantContext tenant, ConsentRequest req) {
        if ((req.email() == null || req.email().isBlank()) && (req.phone() == null || req.phone().isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email or phone is required.");
        }
        UUID orgId = tenant.organizationId();
        Optional<MarketingConsentPreference> existing = req.email() != null && !req.email().isBlank()
            ? consents.findFirstByOrganizationIdAndEmailIgnoreCase(orgId, req.email().trim())
            : consents.findFirstByOrganizationIdAndPhone(orgId, req.phone().trim());

        boolean emailOptIn = req.emailOptedIn() == null || req.emailOptedIn();
        boolean smsOptIn = req.smsOptedIn() == null || req.smsOptedIn();
        boolean suppressed = Boolean.TRUE.equals(req.suppressed());

        if (existing.isPresent()) {
            MarketingConsentPreference pref = existing.get();
            pref.updatePreferences(emailOptIn, smsOptIn, suppressed, req.suppressionReason(), req.consentSource());
            return consents.save(pref);
        }
        return consents.save(new MarketingConsentPreference(
            UUID.randomUUID(), orgId,
            req.email() != null ? req.email().trim() : null,
            req.phone() != null ? req.phone().trim() : null,
            req.contactId(), req.leadId(), emailOptIn, smsOptIn, suppressed,
            req.suppressionReason(), req.consentSource() != null ? req.consentSource() : "Manual Preference"
        ));
    }

    private Map<String, Object> parseCriteria(String json) {
        if (json == null || json.isBlank()) return Map.of();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception ex) {
            return Map.of();
        }
    }

    private static String stringVal(Object v) {
        return v == null || String.valueOf(v).isBlank() ? null : String.valueOf(v).trim();
    }

    private static Integer intVal(Object v) {
        if (v == null || String.valueOf(v).isBlank()) return null;
        try {
            return Integer.parseInt(String.valueOf(v).trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static Boolean boolVal(Object v) {
        if (v == null) return null;
        return Boolean.parseBoolean(String.valueOf(v));
    }

    private static String escapeCsv(String v) {
        if (v == null) return "";
        String clean = v.replace("\"", "\"\"");
        return clean.contains(",") || clean.contains("\"") || clean.contains("\n") ? "\"" + clean + "\"" : clean;
    }
}
