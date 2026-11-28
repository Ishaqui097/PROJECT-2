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
@Table(name = "marketing_email_templates")
public class MarketingEmailTemplate {
    @Id private UUID id;
    @Column(name = "organization_id", nullable = false) private UUID organizationId;
    @Column(nullable = false, length = 180) private String name;
    @Column(nullable = false, length = 60) private String category;
    @Column(name = "subject_line", nullable = false, length = 240) private String subjectLine;
    @Column(name = "preview_text", length = 240) private String previewText;
    @Column(name = "body_html", nullable = false, columnDefinition = "TEXT") private String bodyHtml;
    @Column(name = "body_text", columnDefinition = "TEXT") private String bodyText;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected MarketingEmailTemplate() {}

    public MarketingEmailTemplate(UUID id, UUID organizationId, String name, String category, String subjectLine,
                                  String previewText, String bodyHtml, String bodyText) {
        this.id = id;
        this.organizationId = organizationId;
        this.name = name;
        this.category = category;
        this.subjectLine = subjectLine;
        this.previewText = previewText;
        this.bodyHtml = bodyHtml;
        this.bodyText = bodyText;
    }

    @PrePersist void onCreate() { Instant now = Instant.now(); createdAt = now; updatedAt = now; }
    @PreUpdate void onUpdate() { updatedAt = Instant.now(); }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public String getSubjectLine() { return subjectLine; }
    public String getPreviewText() { return previewText; }
    public String getBodyHtml() { return bodyHtml; }
    public String getBodyText() { return bodyText; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
