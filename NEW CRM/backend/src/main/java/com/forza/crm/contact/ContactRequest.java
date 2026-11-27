package com.forza.crm.contact;

import java.util.UUID;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ContactRequest(
    @NotBlank @Size(max = 100) String firstName,
    @NotBlank @Size(max = 100) String lastName,
    @Email @Size(max = 320) String email,
    @Size(max = 40) String phone,
    @Size(max = 120) String jobTitle,
    @Size(max = 80) String source,
    @NotNull ContactStatus status,
    @Size(max = 4000) String notes,
    UUID companyId,
    @Size(max = 255) String assignedUserSubject
) {}
