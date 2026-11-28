package com.forza.crm.deal;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record DealResponse(
    UUID id,
    String title,
    String pipelineName,
    DealStage stage,
    BigDecimal amount,
    BigDecimal weightedAmount,
    String currency,
    int probability,
    LocalDate expectedCloseDate,
    UUID companyId,
    String companyName,
    UUID contactId,
    String contactName,
    String ownerSubject,
    String lossReason,
    String notes,
    Instant createdAt,
    Instant updatedAt
) {
    public static DealResponse from(Deal deal) {
        BigDecimal weighted = deal.getAmount()
            .multiply(BigDecimal.valueOf(deal.getProbability()))
            .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        return new DealResponse(
            deal.getId(),
            deal.getTitle(),
            deal.getPipelineName(),
            deal.getStage(),
            deal.getAmount(),
            weighted,
            deal.getCurrency(),
            deal.getProbability(),
            deal.getExpectedCloseDate(),
            deal.getCompany() != null ? deal.getCompany().getId() : null,
            deal.getCompany() != null ? deal.getCompany().getName() : null,
            deal.getContact() != null ? deal.getContact().getId() : null,
            deal.getContact() != null ? deal.getContact().getFirstName() + " " + deal.getContact().getLastName() : null,
            deal.getOwnerSubject(),
            deal.getLossReason(),
            deal.getNotes(),
            deal.getCreatedAt(),
            deal.getUpdatedAt()
        );
    }
}
