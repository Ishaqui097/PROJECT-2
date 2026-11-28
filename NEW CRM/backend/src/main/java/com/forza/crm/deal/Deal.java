package com.forza.crm.deal;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import com.forza.crm.company.Company;
import com.forza.crm.contact.Contact;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "deals")
public class Deal {
    @Id private UUID id;
    @Column(name = "organization_id", nullable = false) private UUID organizationId;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "company_id") private Company company;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "contact_id") private Contact contact;
    @Column(nullable = false, length = 180) private String title;
    @Column(name = "pipeline_name", nullable = false, length = 80) private String pipelineName;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) private DealStage stage;
    @Column(nullable = false, precision = 15, scale = 2) private BigDecimal amount;
    @Column(nullable = false, length = 10) private String currency;
    @Column(nullable = false) private int probability;
    @Column(name = "expected_close_date") private LocalDate expectedCloseDate;
    @Column(name = "owner_subject", length = 255) private String ownerSubject;
    @Column(name = "loss_reason", length = 500) private String lossReason;
    @Column(length = 4000) private String notes;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected Deal() {}

    public Deal(UUID id, UUID organizationId, Company company, Contact contact, String title, String pipelineName,
                DealStage stage, BigDecimal amount, String currency, int probability, LocalDate expectedCloseDate,
                String ownerSubject, String lossReason, String notes) {
        this.id = id;
        this.organizationId = organizationId;
        this.company = company;
        this.contact = contact;
        this.title = title;
        this.pipelineName = pipelineName;
        this.stage = stage;
        this.amount = amount;
        this.currency = currency;
        this.probability = probability;
        this.expectedCloseDate = expectedCloseDate;
        this.ownerSubject = ownerSubject;
        this.lossReason = lossReason;
        this.notes = notes;
    }

    @PrePersist void onCreate() { Instant now = Instant.now(); createdAt = now; updatedAt = now; }
    @PreUpdate void onUpdate() { updatedAt = Instant.now(); }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public Company getCompany() { return company; }
    public Contact getContact() { return contact; }
    public String getTitle() { return title; }
    public String getPipelineName() { return pipelineName; }
    public DealStage getStage() { return stage; }
    public BigDecimal getAmount() { return amount; }
    public String getCurrency() { return currency; }
    public int getProbability() { return probability; }
    public LocalDate getExpectedCloseDate() { return expectedCloseDate; }
    public String getOwnerSubject() { return ownerSubject; }
    public String getLossReason() { return lossReason; }
    public String getNotes() { return notes; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void update(Company company, Contact contact, String title, String pipelineName, DealStage stage,
                       BigDecimal amount, String currency, int probability, LocalDate expectedCloseDate,
                       String ownerSubject, String lossReason, String notes) {
        this.company = company;
        this.contact = contact;
        this.title = title;
        this.pipelineName = pipelineName;
        this.stage = stage;
        this.amount = amount;
        this.currency = currency;
        this.probability = probability;
        this.expectedCloseDate = expectedCloseDate;
        this.ownerSubject = ownerSubject;
        this.lossReason = lossReason;
        this.notes = notes;
    }

    public void moveStage(DealStage stage, String lossReason) {
        this.stage = stage;
        this.probability = stage.defaultProbability();
        if (stage == DealStage.CLOSED_LOST && lossReason != null && !lossReason.isBlank()) {
            this.lossReason = lossReason.trim();
        }
    }
}
