package com.forza.crm.lead;

import java.util.UUID;
import jakarta.validation.constraints.Size;

public record LeadConvertRequest(
    UUID existingCompanyId,
    boolean createCompany,
    @Size(max = 180) String companyName
) {}
