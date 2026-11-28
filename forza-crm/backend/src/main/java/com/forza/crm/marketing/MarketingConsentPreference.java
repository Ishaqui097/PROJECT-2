package com.forza.crm.marketing;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "marketing_consent_preferences")
public class MarketingConsentPreference {
    @Id private UUID id;
    @Column(name = "organization_id", nullable = false) private UUID organizationId;
    @Column(length = 320) private String email;
    @Column(length = 40) private String phone;
    @Column(name = "contact_id") private UUID contactId;
    @Column(name = "lead_id") private UUID leadId;
    @Column(name = "email_opted_in", nullable = false) private boolean emailOptedIn;
    @Column(name = "sms_opted_in", nullable = false) private boolean smsOptedIn;
    @Column(nullable = false) private boolean suppressed;
    @Column(name = "suppression_reason", length = 240) private String suppressionReason;
    @Column(name = "consent_source", length = 120) private String consentSource;
    @Column(name = "consented_at") private Instant consentedAt;
    @Column(name = "unsubscribed_at") private Instant unsubscribedAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected MarketingConsentPreference() {}

    public MarketingConsentPreference(UUID id, UUID organizationId, String email, String phone, UUID contactId,
                                      UUID leadId, boolean emailOptedIn, boolean smsOptedIn, boolean suppressed,
                                      String suppressionReason, String consentSource) {
        this.id = id;
        this.organizationId = organizationId;
        this.email = email;
        this.phone = phone;
        this.contactId = contactId;
        this.leadId = leadId;
        this.emailOptedIn = emailOptedIn;
        this.smsOptedIn = smsOptedIn;
        this.suppressed = suppressed;
        this.suppressionReason = suppressionReason;
        this.consentSource = consentSource;
        this.consentedAt = (emailOptedIn || smsOptedIn) && !suppressed ? Instant.now() : null;
        this.unsubscribedAt = suppressed || (!emailOptedIn && !smsOptedIn) ? Instant.now() : null;
    }

    @PrePersist void onCreate() { updatedAt = Instant.now(); }
    @PreUpdate void onUpdate() { updatedAt = Instant.now(); }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public UUID getContactId() { return contactId; }
    public UUID getLeadId() { return leadId; }
    public boolean isEmailOptedIn() { return emailOptedIn; }
    public boolean isSmsOptedIn() { return smsOptedIn; }
    public boolean isSuppressed() { return suppressed; }
    public String getSuppressionReason() { return suppressionReason; }
    public String getConsentSource() { return consentSource; }
    public Instant getConsentedAt() { return consentedAt; }
    public Instant getUnsubscribedAt() { return unsubscribedAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void updatePreferences(boolean emailOptedIn, boolean smsOptedIn, boolean suppressed, String suppressionReason, String consentSource) {
        this.emailOptedIn = emailOptedIn;
        this.smsOptedIn = smsOptedIn;
        this.suppressed = suppressed;
        this.suppressionReason = suppressionReason;
        this.consentSource = consentSource;
        if (suppressed || (!emailOptedIn && !smsOptedIn)) {
            this.unsubscribedAt = Instant.now();
        } else {
            this.consentedAt = Instant.now();
        }
    }
}
