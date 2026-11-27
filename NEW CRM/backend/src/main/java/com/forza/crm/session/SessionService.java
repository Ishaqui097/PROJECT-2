package com.forza.crm.session;

import java.util.UUID;
import com.forza.crm.organization.OrganizationMembershipRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class SessionService {
    private final OrganizationMembershipRepository memberships;
    public SessionService(OrganizationMembershipRepository memberships) { this.memberships = memberships; }

    public SessionResponse currentSession(String subject, String organizationClaim) {
        if (subject == null || subject.isBlank() || organizationClaim == null || organizationClaim.isBlank()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "An organization membership is required.");
        }
        final UUID organizationId;
        try { organizationId = UUID.fromString(organizationClaim); }
        catch (IllegalArgumentException exception) { throw new ResponseStatusException(HttpStatus.FORBIDDEN, "The organization claim is invalid."); }
        String role = memberships.findActiveRole(organizationId, subject)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "No active membership exists for this organization."));
        return new SessionResponse(subject, organizationId, role);
    }
}
