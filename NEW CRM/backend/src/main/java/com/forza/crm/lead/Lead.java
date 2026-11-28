package com.forza.crm.lead;

import java.time.Instant;
import java.util.UUID;
import com.forza.crm.company.Company;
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
@Table(name = "leads")
public class Lead {
    @Id private UUID id;
    @Column(name = "organization_id", nullable = false) private UUID organizationId;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "company_id") private Company company;
    @Column(name = "first_name", nullable = false, length = 100) private String firstName;
    @Column(name = "last_name", nullable = false, length = 100) private String lastName;
    @Column(length = 320) private String email;
    @Column(length = 40) private String phone;
    @Column(name = "job_title", length = 120) private String jobTitle;
    @Column(name = "company_name", length = 180) private String companyName;
    @Column(length = 80) private String source;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) private LeadStatus status;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private LeadPriority priority;
    @Column(nullable = false) private int score;
    @Column(length = 4000) private String notes;
    @Column(name = "owner_subject", length = 255) private String ownerSubject;
    @Column(name = "converted_contact_id") private UUID convertedContactId;
    @Column(name = "converted_company_id") private UUID convertedCompanyId;
    @Column(name = "converted_at") private Instant convertedAt;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected Lead() {}

    public Lead(UUID id, UUID organizationId, Company company, String firstName, String lastName, String email,
                String phone, String jobTitle, String companyName, String source, LeadStatus status,
                LeadPriority priority, int score, String notes, String ownerSubject) {
        this.id = id;
        this.organizationId = organizationId;
        this.company = company;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.phone = phone;
        this.jobTitle = jobTitle;
        this.companyName = companyName;
        this.source = source;
        this.status = status;
        this.priority = priority;
        this.score = score;
        this.notes = notes;
        this.ownerSubject = ownerSubject;
    }

    @PrePersist void onCreate() { Instant now = Instant.now(); createdAt = now; updatedAt = now; }
    @PreUpdate void onUpdate() { updatedAt = Instant.now(); }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public Company getCompany() { return company; }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getJobTitle() { return jobTitle; }
    public String getCompanyName() { return companyName; }
    public String getSource() { return source; }
    public LeadStatus getStatus() { return status; }
    public LeadPriority getPriority() { return priority; }
    public int getScore() { return score; }
    public String getNotes() { return notes; }
    public String getOwnerSubject() { return ownerSubject; }
    public UUID getConvertedContactId() { return convertedContactId; }
    public UUID getConvertedCompanyId() { return convertedCompanyId; }
    public Instant getConvertedAt() { return convertedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void update(Company company, String firstName, String lastName, String email, String phone,
                       String jobTitle, String companyName, String source, LeadStatus status,
                       LeadPriority priority, int score, String notes, String ownerSubject) {
        this.company = company;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.phone = phone;
        this.jobTitle = jobTitle;
        this.companyName = companyName;
        this.source = source;
        this.status = status;
        this.priority = priority;
        this.score = score;
        this.notes = notes;
        this.ownerSubject = ownerSubject;
    }

    public void markConverted(UUID contactId, UUID companyId) {
        this.status = LeadStatus.CONVERTED;
        this.convertedContactId = contactId;
        this.convertedCompanyId = companyId;
        this.convertedAt = Instant.now();
    }

    public void applyScore(int score, LeadPriority priority) {
        this.score = Math.max(0, Math.min(100, score));
        if (priority != null) {
            this.priority = priority;
        }
    }
}
