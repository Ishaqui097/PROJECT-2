package com.forza.crm.company;

import java.time.Instant;
import java.util.UUID;

public record CompanyResponse(UUID id, String name, String website, String industry, CompanySize companySize,
    String phone, String address, String city, String state, String country, String ownerSubject, String description,
    CompanyStatus status, long contactCount, Instant createdAt, Instant updatedAt) {
    public static CompanyResponse from(Company company) {
        return from(company, 0L);
    }

    public static CompanyResponse from(Company company, long contactCount) {
        return new CompanyResponse(company.getId(), company.getName(), company.getWebsite(), company.getIndustry(),
            company.getCompanySize(), company.getPhone(), company.getAddress(), company.getCity(), company.getState(),
            company.getCountry(), company.getOwnerSubject(), company.getDescription(), company.getStatus(),
            contactCount, company.getCreatedAt(), company.getUpdatedAt());
    }
}
