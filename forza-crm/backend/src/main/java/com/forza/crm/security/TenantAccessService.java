package com.forza.crm.security;

import java.util.UUID;
import com.forza.crm.organization.OrganizationMembershipRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TenantAccessService {
    private final OrganizationMembershipRepository memberships;
    public TenantAccessService(OrganizationMembershipRepository memberships) { this.memberships = memberships; }

    public TenantContext require(Jwt jwt) {
        if (jwt == null || jwt.getSubject() == null || jwt.getClaimAsString("organization_id") == null)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "An active organization membership is required.");
        UUID organizationId;
        try { organizationId = UUID.fromString(jwt.getClaimAsString("organization_id")); }
        catch (IllegalArgumentException exception) { throw new ResponseStatusException(HttpStatus.FORBIDDEN, "The organization claim is invalid."); }
        String role = memberships.findActiveRole(organizationId, jwt.getSubject())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "No active membership exists for this organization."));
        return new TenantContext(organizationId, jwt.getSubject(), role);
    }

    public void requireWrite(TenantContext tenant) {
        if ("READ_ONLY".equals(tenant.role())) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Your role does not allow changes.");
    }

    public void requireManager(TenantContext tenant) {
        if (!java.util.Set.of("OWNER", "ADMIN", "MANAGER").contains(tenant.role()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "A manager role is required for this action.");
    }
}
