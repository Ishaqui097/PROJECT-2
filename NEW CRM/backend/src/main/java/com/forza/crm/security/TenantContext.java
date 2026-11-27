package com.forza.crm.security;

import java.util.UUID;

public record TenantContext(UUID organizationId, String subject, String role) {}
