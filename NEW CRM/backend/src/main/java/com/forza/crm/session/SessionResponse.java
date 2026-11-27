package com.forza.crm.session;

import java.util.UUID;

public record SessionResponse(String subject, UUID organizationId, String role) {}
