package com.forza.crm.company;

import java.time.Instant;
import java.util.UUID;

public record CompanyResponse(UUID id, String name, String website, String industry, CompanySize companySize,
    String city, String state, String country, String description, CompanyStatus status,
    Instant createdAt, Instant updatedAt) {
    public static CompanyResponse from(Company company) {
        return new CompanyResponse(company.getId(), company.getName(), company.getWebsite(), company.getIndustry(),
            company.getCompanySize(), company.getCity(), company.getState(), company.getCountry(), company.getDescription(),
            company.getStatus(), company.getCreatedAt(), company.getUpdatedAt());
    }
}
