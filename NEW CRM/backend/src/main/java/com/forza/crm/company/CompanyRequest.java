package com.forza.crm.company;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CompanyRequest(
    @NotBlank @Size(max = 180) String name,
    @Size(max = 400) @Pattern(regexp = "^(https?://[^\\s]+)?$", message = "Website must start with http:// or https://") String website,
    @Size(max = 120) String industry,
    CompanySize companySize,
    @Size(max = 40) String phone,
    @Size(max = 255) String address,
    @Size(max = 100) String city,
    @Size(max = 100) String state,
    @Size(max = 100) String country,
    @Size(max = 255) String ownerSubject,
    @Size(max = 4000) String description,
    @NotNull CompanyStatus status
) {}
