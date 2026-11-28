package com.forza.crm.contact;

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
@Table(name = "contacts")
public class Contact {
    @Id private UUID id;
    @Column(name = "organization_id", nullable = false) private UUID organizationId;
    @Column(name = "first_name", nullable = false, length = 100) private String firstName;
    @Column(name = "last_name", nullable = false, length = 100) private String lastName;
    @Column(length = 320) private String email;
    @Column(length = 40) private String phone;
    @Column(name = "job_title", length = 120) private String jobTitle;
    @Column(length = 80) private String source;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private ContactStatus status;
    @Column(length = 4000) private String notes;
    @Column(name = "assigned_user_subject", length = 255) private String assignedUserSubject;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "company_id") private Company company;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected Contact() {}
    public Contact(UUID id, UUID organizationId, String firstName, String lastName, String email,
                   String phone, String jobTitle, String source, ContactStatus status, String notes, Company company, String assignedUserSubject) {
        this.id = id; this.organizationId = organizationId; this.firstName = firstName; this.lastName = lastName;
        this.email = email; this.phone = phone; this.jobTitle = jobTitle; this.source = source;
        this.status = status; this.notes = notes; this.company = company; this.assignedUserSubject = assignedUserSubject;
    }
    @PrePersist void onCreate() { Instant now = Instant.now(); createdAt = now; updatedAt = now; }
    @PreUpdate void onUpdate() { updatedAt = Instant.now(); }
    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getJobTitle() { return jobTitle; }
    public String getSource() { return source; }
    public ContactStatus getStatus() { return status; }
    public String getNotes() { return notes; }
    public String getAssignedUserSubject() { return assignedUserSubject; }
    public Company getCompany() { return company; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void update(String firstName, String lastName, String email, String phone, String jobTitle,
                       String source, ContactStatus status, String notes, Company company, String assignedUserSubject) {
        this.firstName = firstName; this.lastName = lastName; this.email = email; this.phone = phone;
        this.jobTitle = jobTitle; this.source = source; this.status = status; this.notes = notes; this.company = company;
        this.assignedUserSubject = assignedUserSubject;
    }
}
