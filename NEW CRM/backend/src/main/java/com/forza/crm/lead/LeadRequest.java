package com.forza.crm.lead;

import java.util.UUID;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record LeadRequest(
    @NotBlank(message = "First name is required.") @Size(max = 100) String firstName,
    @NotBlank(message = "Last name is required.") @Size(max = 100) String lastName,
    @Email(message = "Enter a valid email address.") @Size(max = 320) String email,
    @Size(max = 40) String phone,
    @Size(max = 120) String jobTitle,
    UUID companyId,
    @Size(max = 180) String companyName,
    @Size(max = 80) String source,
    @NotNull LeadStatus status,
    @NotNull LeadPriority priority,
    @Min(0) @Max(100) Integer score,
    @Size(max = 4000) String notes,
    @Size(max = 255) String ownerSubject
) {}
