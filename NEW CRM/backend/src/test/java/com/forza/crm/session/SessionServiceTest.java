package com.forza.crm.session;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;
import com.forza.crm.organization.OrganizationMembershipRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class SessionServiceTest {
    @Mock OrganizationMembershipRepository memberships;
    SessionService service;
    @BeforeEach void setUp() { service = new SessionService(memberships); }

    @Test void returnsTheVerifiedOrganizationMembership() {
        UUID organization = UUID.randomUUID();
        when(memberships.findActiveRole(organization, "identity-123")).thenReturn(Optional.of("OWNER"));
        assertThat(service.currentSession("identity-123", organization.toString()))
            .isEqualTo(new SessionResponse("identity-123", organization, "OWNER"));
    }
    @Test void rejectsMissingOrganizationClaim() {
        assertThatThrownBy(() -> service.currentSession("identity-123", null)).isInstanceOf(ResponseStatusException.class);
    }
    @Test void rejectsNoActiveMembership() {
        UUID organization = UUID.randomUUID();
        when(memberships.findActiveRole(organization, "identity-123")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.currentSession("identity-123", organization.toString())).isInstanceOf(ResponseStatusException.class);
    }
}
