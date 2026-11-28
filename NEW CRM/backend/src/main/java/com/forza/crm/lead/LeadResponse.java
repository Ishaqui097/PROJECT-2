package com.forza.crm.lead;

import java.time.Instant;
import java.util.UUID;

public record LeadResponse(
    UUID id,
    String firstName,
    String lastName,
    String fullName,
    String email,
    String phone,
    String jobTitle,
    UUID companyId,
    String companyName,
    String source,
    LeadStatus status,
    LeadPriority priority,
    int score,
    String notes,
    String ownerSubject,
    UUID convertedContactId,
    UUID convertedCompanyId,
    Instant convertedAt,
    Instant createdAt,
    Instant updatedAt
) {
    public static LeadResponse from(Lead lead) {
        UUID resolvedCompanyId = lead.getCompany() != null ? lead.getCompany().getId() : null;
        String resolvedCompanyName = lead.getCompany() != null ? lead.getCompany().getName() : lead.getCompanyName();
        return new LeadResponse(
            lead.getId(),
            lead.getFirstName(),
            lead.getLastName(),
            lead.getFirstName() + " " + lead.getLastName(),
            lead.getEmail(),
            lead.getPhone(),
            lead.getJobTitle(),
            resolvedCompanyId,
            resolvedCompanyName,
            lead.getSource(),
            lead.getStatus(),
            lead.getPriority(),
            lead.getScore(),
            lead.getNotes(),
            lead.getOwnerSubject(),
            lead.getConvertedContactId(),
            lead.getConvertedCompanyId(),
            lead.getConvertedAt(),
            lead.getCreatedAt(),
            lead.getUpdatedAt()
        );
    }
}
