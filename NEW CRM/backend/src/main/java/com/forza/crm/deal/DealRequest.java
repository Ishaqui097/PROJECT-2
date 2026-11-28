package com.forza.crm.deal;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record DealRequest(
    @NotBlank(message = "Deal title is required.") @Size(max = 180) String title,
    @Size(max = 80) String pipelineName,
    @NotNull DealStage stage,
    @NotNull @DecimalMin(value = "0.0", inclusive = true) BigDecimal amount,
    @Size(max = 10) String currency,
    @Min(0) @Max(100) Integer probability,
    LocalDate expectedCloseDate,
    UUID companyId,
    UUID contactId,
    @Size(max = 255) String ownerSubject,
    @Size(max = 500) String lossReason,
    @Size(max = 4000) String notes
) {}
