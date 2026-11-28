package com.forza.crm.lead;

import java.util.UUID;

public record LeadConvertResponse(
    LeadResponse lead,
    UUID contactId,
    UUID companyId,
    boolean createdNewContact,
    boolean createdNewCompany
) {}
