package com.forza.crm.activity;

import java.time.Instant;
import java.util.UUID;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ActivityRequest(
    @NotNull ActivityType type,
    @NotBlank(message = "Activity subject is required.") @Size(max = 180) String subject,
    @Size(max = 4000) String description,
    @NotNull ActivityStatus status,
    @NotNull ActivityPriority priority,
    Instant dueAt,
    @Size(max = 255) String ownerSubject,
    UUID contactId,
    UUID companyId,
    UUID leadId,
    UUID dealId
) {}
