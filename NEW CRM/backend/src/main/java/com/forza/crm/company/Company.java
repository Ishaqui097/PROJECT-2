package com.forza.crm.company;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "companies")
public class Company {
    @Id private UUID id;
    @Column(name = "organization_id", nullable = false) private UUID organizationId;
    @Column(nullable = false, length = 180) private String name;
    @Column(length = 400) private String website;
    @Column(length = 120) private String industry;
    @Enumerated(EnumType.STRING) @Column(name = "company_size", length = 20) private CompanySize companySize;
    @Column(length = 100) private String city;
    @Column(length = 100) private String state;
    @Column(length = 100) private String country;
    @Column(length = 40) private String phone;
    @Column(length = 255) private String address;
    @Column(name = "owner_subject", length = 255) private String ownerSubject;
    @Column(length = 4000) private String description;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private CompanyStatus status;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected Company() {}
    public Company(UUID id, UUID organizationId, String name, String website, String industry, CompanySize companySize,
                   String city, String state, String country, String description, CompanyStatus status) {
        this(id, organizationId, name, website, industry, companySize, null, null, city, state, country, null, description, status);
    }
    public Company(UUID id, UUID organizationId, String name, String website, String industry, CompanySize companySize,
                   String phone, String address, String city, String state, String country, String ownerSubject, String description, CompanyStatus status) {
        this.id = id; this.organizationId = organizationId; this.name = name; this.website = website;
        this.industry = industry; this.companySize = companySize; this.phone = phone; this.address = address;
        this.city = city; this.state = state; this.country = country; this.ownerSubject = ownerSubject;
        this.description = description; this.status = status;
    }
    @PrePersist void onCreate() { Instant now = Instant.now(); createdAt = now; updatedAt = now; }
    @PreUpdate void onUpdate() { updatedAt = Instant.now(); }
    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public String getName() { return name; }
    public String getWebsite() { return website; }
    public String getIndustry() { return industry; }
    public CompanySize getCompanySize() { return companySize; }
    public String getPhone() { return phone; }
    public String getAddress() { return address; }
    public String getCity() { return city; }
    public String getState() { return state; }
    public String getCountry() { return country; }
    public String getOwnerSubject() { return ownerSubject; }
    public String getDescription() { return description; }
    public CompanyStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void update(String name, String website, String industry, CompanySize companySize,
                       String city, String state, String country, String description, CompanyStatus status) {
        update(name, website, industry, companySize, this.phone, this.address, city, state, country, this.ownerSubject, description, status);
    }
    public void update(String name, String website, String industry, CompanySize companySize,
                       String phone, String address, String city, String state, String country, String ownerSubject,
                       String description, CompanyStatus status) {
        this.name = name; this.website = website; this.industry = industry; this.companySize = companySize;
        this.phone = phone; this.address = address; this.city = city; this.state = state;
        this.country = country; this.ownerSubject = ownerSubject; this.description = description; this.status = status;
    }
}
