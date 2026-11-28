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
@Table(name = "marketing_brand_profiles")
public class MarketingBrandProfile {
    @Id private UUID id;
    @Column(name = "organization_id", nullable = false) private UUID organizationId;
    @Column(name = "brand_name", nullable = false, length = 180) private String brandName;
    @Column(length = 240) private String tagline;
    @Column(name = "primary_color", nullable = false, length = 32) private String primaryColor;
    @Column(name = "secondary_color", nullable = false, length = 32) private String secondaryColor;
    @Column(name = "logo_url", length = 500) private String logoUrl;
    @Column(name = "tone_of_voice", nullable = false, length = 180) private String toneOfVoice;
    @Column(name = "target_audience", length = 1000) private String targetAudience;
    @Column(name = "messaging_guidelines", length = 4000) private String messagingGuidelines;
    @Column(name = "approved_claims", length = 4000) private String approvedClaims;
    @Column(name = "forbidden_terms", length = 1000) private String forbiddenTerms;
    @Column(name = "is_default", nullable = false) private boolean isDefault;
    @Column(name = "updated_by_subject", length = 255) private String updatedBySubject;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected MarketingBrandProfile() {}

    public MarketingBrandProfile(UUID id, UUID organizationId, String brandName, String tagline, String primaryColor,
                                 String secondaryColor, String logoUrl, String toneOfVoice, String targetAudience,
                                 String messagingGuidelines, String approvedClaims, String forbiddenTerms,
                                 boolean isDefault, String updatedBySubject) {
        this.id = id;
        this.organizationId = organizationId;
        this.brandName = brandName;
        this.tagline = tagline;
        this.primaryColor = primaryColor;
        this.secondaryColor = secondaryColor;
        this.logoUrl = logoUrl;
        this.toneOfVoice = toneOfVoice;
        this.targetAudience = targetAudience;
        this.messagingGuidelines = messagingGuidelines;
        this.approvedClaims = approvedClaims;
        this.forbiddenTerms = forbiddenTerms;
        this.isDefault = isDefault;
        this.updatedBySubject = updatedBySubject;
    }

    @PrePersist void onCreate() { Instant now = Instant.now(); createdAt = now; updatedAt = now; }
    @PreUpdate void onUpdate() { updatedAt = Instant.now(); }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public String getBrandName() { return brandName; }
    public String getTagline() { return tagline; }
    public String getPrimaryColor() { return primaryColor; }
    public String getSecondaryColor() { return secondaryColor; }
    public String getLogoUrl() { return logoUrl; }
    public String getToneOfVoice() { return toneOfVoice; }
    public String getTargetAudience() { return targetAudience; }
    public String getMessagingGuidelines() { return messagingGuidelines; }
    public String getApprovedClaims() { return approvedClaims; }
    public String getForbiddenTerms() { return forbiddenTerms; }
    public boolean isDefault() { return isDefault; }
    public String getUpdatedBySubject() { return updatedBySubject; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void update(String brandName, String tagline, String primaryColor, String secondaryColor, String logoUrl,
                       String toneOfVoice, String targetAudience, String messagingGuidelines, String approvedClaims,
                       String forbiddenTerms, String updatedBySubject) {
        this.brandName = brandName;
        this.tagline = tagline;
        this.primaryColor = primaryColor;
        this.secondaryColor = secondaryColor;
        this.logoUrl = logoUrl;
        this.toneOfVoice = toneOfVoice;
        this.targetAudience = targetAudience;
        this.messagingGuidelines = messagingGuidelines;
        this.approvedClaims = approvedClaims;
        this.forbiddenTerms = forbiddenTerms;
        this.updatedBySubject = updatedBySubject;
    }
}
