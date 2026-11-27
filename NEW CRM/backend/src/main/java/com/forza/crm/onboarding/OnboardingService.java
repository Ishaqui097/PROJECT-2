package com.forza.crm.onboarding;

import java.util.Locale;
import java.util.UUID;
import com.forza.crm.auth.AuthDtos.AuthSessionResponse;
import com.forza.crm.auth.AuthDtos.WorkspaceSummary;
import com.forza.crm.auth.AuthService;
import com.forza.crm.auth.AuthTokenService;
import com.forza.crm.common.InputValidation;
import com.forza.crm.onboarding.OnboardingDtos.CompleteOnboardingRequest;
import com.forza.crm.onboarding.OnboardingDtos.SlugAvailabilityResponse;
import com.forza.crm.organization.Organization;
import com.forza.crm.organization.OrganizationMembership;
import com.forza.crm.organization.OrganizationMembershipRepository;
import com.forza.crm.organization.OrganizationRepository;
import com.forza.crm.security.TenantAccessService;
import com.forza.crm.security.TenantContext;
import com.forza.crm.user.AppUser;
import com.forza.crm.user.AppUserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OnboardingService {
    private final AppUserRepository users;
    private final OrganizationRepository organizations;
    private final OrganizationMembershipRepository memberships;
    private final AuthTokenService tokenService;
    private final TenantAccessService tenantAccess;

    public OnboardingService(
        AppUserRepository users,
        OrganizationRepository organizations,
        OrganizationMembershipRepository memberships,
        AuthTokenService tokenService,
        TenantAccessService tenantAccess
    ) {
        this.users = users;
        this.organizations = organizations;
        this.memberships = memberships;
        this.tokenService = tokenService;
        this.tenantAccess = tenantAccess;
    }

    @Transactional
    public AuthSessionResponse completeOnboarding(Jwt jwt, CompleteOnboardingRequest request) {
        if (jwt == null || jwt.getSubject() == null || jwt.getSubject().isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required.");
        }

        AppUser user = users.findByIdentitySubject(jwt.getSubject())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User account not found."));

        if (user.isOnboardingCompleted() || memberships.existsByUserIdAndStatus(user.getId(), "ACTIVE")) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Workspace onboarding has already been completed.");
        }

        if (!InputValidation.isValidPersonName(request.firstName())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please enter a valid first name.");
        }
        if (!InputValidation.isValidPersonName(request.lastName())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please enter a valid last name.");
        }
        if (!InputValidation.isValidPhone(request.phone())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please enter a valid phone number.");
        }
        if (!InputValidation.isValidOptionalText(request.jobTitle())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please enter a valid job title.");
        }
        if (!InputValidation.isValidCompanyName(request.workspaceName())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please enter a valid company name.");
        }
        if (!InputValidation.isValidWebsite(request.website())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please enter a valid company website.");
        }
        if (!InputValidation.isValidOptionalText(request.industry())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please enter a valid industry.");
        }

        String workspaceName = request.workspaceName().trim();
        String slug = resolveSlug(request.workspaceSlug(), workspaceName);
        if (organizations.existsBySlugIgnoreCase(slug)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This workspace identifier is already in use.");
        }

        Organization organization = new Organization(
            UUID.randomUUID(),
            workspaceName,
            slug,
            trimToNull(request.website()),
            trimToNull(request.industry()),
            request.companySize()
        );
        organizations.save(organization);

        user.completeProfileAndOnboarding(
            request.firstName().trim(),
            request.lastName().trim(),
            trimToNull(request.jobTitle()),
            trimToNull(request.phone())
        );
        users.save(user);

        OrganizationMembership membership = new OrganizationMembership(
            UUID.randomUUID(),
            organization.getId(),
            user.getId(),
            "OWNER"
        );
        memberships.save(membership);

        UUID existingSessionId = parseUuidOrNull(jwt.getClaimAsString("sid"));
        AuthTokenService.IssuedToken issued = tokenService.issueSessionToken(
            user,
            organization.getId(),
            false,
            existingSessionId
        );

        WorkspaceSummary workspaceSummary = new WorkspaceSummary(
            organization.getId(),
            organization.getName(),
            organization.getSlug(),
            organization.getWebsite(),
            organization.getIndustry(),
            organization.getCompanySize(),
            membership.getRole()
        );

        return new AuthSessionResponse(
            issued.accessToken(),
            issued.expiresAt(),
            AuthService.toUserSummary(user),
            workspaceSummary
        );
    }

    @Transactional(readOnly = true)
    public SlugAvailabilityResponse checkSlugAvailability(String rawSlug) {
        String normalized = normalizeSlug(rawSlug);
        if (normalized.isBlank() || !normalized.matches("^[a-z0-9]+(-[a-z0-9]+)*$")) {
            return new SlugAvailabilityResponse(normalized, false);
        }
        return new SlugAvailabilityResponse(normalized, !organizations.existsBySlugIgnoreCase(normalized));
    }

    @Transactional(readOnly = true)
    public WorkspaceSummary currentWorkspace(Jwt jwt) {
        TenantContext tenant = tenantAccess.require(jwt);
        Organization org = organizations.findById(tenant.organizationId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Workspace not found."));
        return new WorkspaceSummary(
            org.getId(),
            org.getName(),
            org.getSlug(),
            org.getWebsite(),
            org.getIndustry(),
            org.getCompanySize(),
            tenant.role()
        );
    }

    private String resolveSlug(String requestedSlug, String workspaceName) {
        String candidate = requestedSlug == null || requestedSlug.isBlank()
            ? normalizeSlug(workspaceName)
            : normalizeSlug(requestedSlug);
        if (candidate.isBlank()) {
            candidate = "workspace-" + UUID.randomUUID().toString().substring(0, 6);
        }
        if (candidate.length() > 80) {
            candidate = candidate.substring(0, 80).replaceAll("-+$", "");
        }
        if (!candidate.matches("^[a-z0-9]+(-[a-z0-9]+)*$")) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Workspace identifier may only contain lowercase letters, numbers, and hyphens."
            );
        }
        return candidate;
    }

    public static String normalizeSlug(String value) {
        if (value == null) return "";
        return value.trim()
            .toLowerCase(Locale.ROOT)
            .replaceAll("[^a-z0-9]+", "-")
            .replaceAll("^-+|-+$", "");
    }

    private static String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static UUID parseUuidOrNull(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }
}
