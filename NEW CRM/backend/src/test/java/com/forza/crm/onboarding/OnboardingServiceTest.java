package com.forza.crm.onboarding;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import com.forza.crm.auth.AuthDtos.AuthSessionResponse;
import com.forza.crm.auth.AuthTokenService;
import com.forza.crm.company.CompanySize;
import com.forza.crm.onboarding.OnboardingDtos.CompleteOnboardingRequest;
import com.forza.crm.organization.Organization;
import com.forza.crm.organization.OrganizationMembership;
import com.forza.crm.organization.OrganizationMembershipRepository;
import com.forza.crm.organization.OrganizationRepository;
import com.forza.crm.security.TenantAccessService;
import com.forza.crm.user.AppUser;
import com.forza.crm.user.AppUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class OnboardingServiceTest {
    @Mock AppUserRepository users;
    @Mock OrganizationRepository organizations;
    @Mock OrganizationMembershipRepository memberships;
    @Mock AuthTokenService tokenService;
    @Mock TenantAccessService tenantAccess;

    OnboardingService service;

    @BeforeEach
    void setUp() {
        service = new OnboardingService(users, organizations, memberships, tokenService, tenantAccess);
    }

    private static Jwt jwtFor(String subject) {
        return Jwt.withTokenValue("tok")
            .header("alg", "HS256")
            .subject(subject)
            .claim("sid", UUID.randomUUID().toString())
            .build();
    }

    @Test
    void completeOnboardingCreatesOrganizationOwnerMembershipAndPersistsCompletion() {
        AppUser user = new AppUser(UUID.randomUUID(), "sub-1", "aarav@acme.test", "Aarav", "Sharma", "hash");
        when(users.findByIdentitySubject("sub-1")).thenReturn(Optional.of(user));
        when(memberships.existsByUserIdAndStatus(user.getId(), "ACTIVE")).thenReturn(false);
        when(organizations.existsBySlugIgnoreCase("acme-ops")).thenReturn(false);
        when(tokenService.issueSessionToken(eq(user), any(UUID.class), eq(false), any(UUID.class)))
            .thenReturn(new AuthTokenService.IssuedToken("new-jwt", Instant.now().plusSeconds(3600), UUID.randomUUID()));

        AuthSessionResponse response = service.completeOnboarding(
            jwtFor("sub-1"),
            new CompleteOnboardingRequest("Aarav", "Sharma", "VP Ops", "+1 555 010 2020", "Acme Ops", "acme-ops", "https://acme.test", CompanySize.MEDIUM, "Software")
        );

        ArgumentCaptor<Organization> orgCaptor = ArgumentCaptor.forClass(Organization.class);
        verify(organizations).save(orgCaptor.capture());
        assertThat(orgCaptor.getValue().getSlug()).isEqualTo("acme-ops");

        ArgumentCaptor<OrganizationMembership> memberCaptor = ArgumentCaptor.forClass(OrganizationMembership.class);
        verify(memberships).save(memberCaptor.capture());
        assertThat(memberCaptor.getValue().getRole()).isEqualTo("OWNER");

        assertThat(user.isOnboardingCompleted()).isTrue();
        assertThat(response.accessToken()).isEqualTo("new-jwt");
        assertThat(response.organization().role()).isEqualTo("OWNER");
    }

    @Test
    void completeOnboardingRejectsDuplicateSubmission() {
        AppUser user = new AppUser(UUID.randomUUID(), "sub-1", "aarav@acme.test", "Aarav", "Sharma", "hash");
        user.completeProfileAndOnboarding("Aarav", "Sharma", null, null);
        when(users.findByIdentitySubject("sub-1")).thenReturn(Optional.of(user));

        assertThatThrownBy(() ->
            service.completeOnboarding(
                jwtFor("sub-1"),
                new CompleteOnboardingRequest("Aarav", "Sharma", null, "+1 555 010 2020", "Acme Ops", "acme-ops", "https://acme.test", null, null)
            )
        )
            .isInstanceOf(ResponseStatusException.class)
            .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
            .isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void completeOnboardingRejectsDuplicateWorkspaceSlug() {
        AppUser user = new AppUser(UUID.randomUUID(), "sub-1", "aarav@acme.test", "Aarav", "Sharma", "hash");
        when(users.findByIdentitySubject("sub-1")).thenReturn(Optional.of(user));
        when(memberships.existsByUserIdAndStatus(user.getId(), "ACTIVE")).thenReturn(false);
        when(organizations.existsBySlugIgnoreCase("taken-slug")).thenReturn(true);

        assertThatThrownBy(() ->
            service.completeOnboarding(
                jwtFor("sub-1"),
                new CompleteOnboardingRequest("Aarav", "Sharma", null, "+1 555 010 2020", "Taken Org", "taken-slug", "https://taken.test", null, null)
            )
        )
            .isInstanceOf(ResponseStatusException.class)
            .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
            .isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void completeOnboardingRejectsIllogicalCompanyNamePhoneAndWebsite() {
        AppUser user = new AppUser(UUID.randomUUID(), "sub-1", "aarav@acme.test", "Aarav", "Sharma", "hash");
        when(users.findByIdentitySubject("sub-1")).thenReturn(Optional.of(user));
        when(memberships.existsByUserIdAndStatus(user.getId(), "ACTIVE")).thenReturn(false);

        assertThatThrownBy(() ->
            service.completeOnboarding(
                jwtFor("sub-1"),
                new CompleteOnboardingRequest("Aarav", "Sharma", null, "+1 555 010 2020", "jhab ha a hdb", "jhab-ha-a-hdb", "https://acme.test", null, null)
            )
        )
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                assertThat(rse.getReason()).isEqualTo("Please enter a valid company name.");
            });

        assertThatThrownBy(() ->
            service.completeOnboarding(
                jwtFor("sub-1"),
                new CompleteOnboardingRequest("Aarav", "Sharma", null, "123", "Acme Ops", "acme-ops", "https://acme.test", null, null)
            )
        )
            .isInstanceOf(ResponseStatusException.class)
            .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
            .isEqualTo(HttpStatus.BAD_REQUEST);

        assertThatThrownBy(() ->
            service.completeOnboarding(
                jwtFor("sub-1"),
                new CompleteOnboardingRequest("Aarav", "Sharma", null, "+1 555 010 2020", "Acme Ops", "acme-ops", "not-a-website", null, null)
            )
        )
            .isInstanceOf(ResponseStatusException.class)
            .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
            .isEqualTo(HttpStatus.BAD_REQUEST);
    }
}
