package com.forza.crm.auth;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import com.forza.crm.auth.AuthDtos.AuthSessionResponse;
import com.forza.crm.auth.AuthDtos.CurrentUserResponse;
import com.forza.crm.auth.AuthDtos.ForgotPasswordRequest;
import com.forza.crm.auth.AuthDtos.ForgotPasswordResponse;
import com.forza.crm.auth.AuthDtos.LoginRequest;
import com.forza.crm.auth.AuthDtos.MessageResponse;
import com.forza.crm.auth.AuthDtos.ResetPasswordRequest;
import com.forza.crm.auth.AuthDtos.SignupRequest;
import com.forza.crm.auth.AuthDtos.UserSummary;
import com.forza.crm.auth.AuthDtos.WorkspaceSummary;
import com.forza.crm.common.InputValidation;
import com.forza.crm.organization.Organization;
import com.forza.crm.organization.OrganizationMembership;
import com.forza.crm.organization.OrganizationMembershipRepository;
import com.forza.crm.organization.OrganizationRepository;
import com.forza.crm.user.AppUser;
import com.forza.crm.user.AppUserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {
    private static final String GENERIC_FORGOT_MESSAGE =
        "If an account exists for that email address, password reset instructions have been sent.";

    private final AppUserRepository users;
    private final OrganizationRepository organizations;
    private final OrganizationMembershipRepository memberships;
    private final PasswordResetTokenRepository resetTokens;
    private final AuthSessionRepository sessions;
    private final PasswordEncoder passwordEncoder;
    private final AuthTokenService tokenService;
    private final PasswordResetEmailService emailService;
    private final SignupNotificationService signupNotificationService;
    private final boolean exposeDevResetToken;

    public AuthService(
        AppUserRepository users,
        OrganizationRepository organizations,
        OrganizationMembershipRepository memberships,
        PasswordResetTokenRepository resetTokens,
        AuthSessionRepository sessions,
        PasswordEncoder passwordEncoder,
        AuthTokenService tokenService,
        PasswordResetEmailService emailService,
        boolean exposeDevResetToken
    ) {
        this(users, organizations, memberships, resetTokens, sessions, passwordEncoder, tokenService, emailService, null, exposeDevResetToken);
    }

    @Autowired
    public AuthService(
        AppUserRepository users,
        OrganizationRepository organizations,
        OrganizationMembershipRepository memberships,
        PasswordResetTokenRepository resetTokens,
        AuthSessionRepository sessions,
        PasswordEncoder passwordEncoder,
        AuthTokenService tokenService,
        PasswordResetEmailService emailService,
        SignupNotificationService signupNotificationService,
        @Value("${app.auth.expose-dev-reset-token:false}") boolean exposeDevResetToken
    ) {
        this.users = users;
        this.organizations = organizations;
        this.memberships = memberships;
        this.resetTokens = resetTokens;
        this.sessions = sessions;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.emailService = emailService;
        this.signupNotificationService = signupNotificationService;
        this.exposeDevResetToken = exposeDevResetToken;
    }

    @Transactional
    public AuthSessionResponse signup(SignupRequest request) {
        if (!InputValidation.isValidPersonName(request.firstName())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please enter a valid first name.");
        }
        if (!InputValidation.isValidPersonName(request.lastName())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please enter a valid last name.");
        }
        PasswordPolicy.validate(request.password(), request.confirmPassword());
        String normalizedEmail = request.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists.");
        }

        AppUser user = new AppUser(
            UUID.randomUUID(),
            UUID.randomUUID().toString(),
            normalizedEmail,
            request.firstName().trim(),
            request.lastName().trim(),
            passwordEncoder.encode(request.password())
        );
        users.save(user);

        AuthTokenService.IssuedToken issued = tokenService.issueSessionToken(user, null, false, null);
        if (signupNotificationService != null) {
            signupNotificationService.notifyNewSignup(user, null);
        }
        return new AuthSessionResponse(issued.accessToken(), issued.expiresAt(), toUserSummary(user), null);
    }

    @Transactional
    public AuthSessionResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        AppUser user = users.findByEmailIgnoreCase(normalizedEmail)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password."));

        if (!"ACTIVE".equals(user.getStatus())
            || user.getPasswordHash() == null
            || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password.");
        }

        WorkspaceSummary workspace = resolveWorkspace(user.getId(), null);
        UUID orgId = workspace == null ? null : workspace.id();
        AuthTokenService.IssuedToken issued = tokenService.issueSessionToken(user, orgId, request.rememberMe(), null);
        return new AuthSessionResponse(issued.accessToken(), issued.expiresAt(), toUserSummary(user), workspace);
    }

    @Transactional
    public void logout(Jwt jwt) {
        tokenService.revokeSession(jwt);
    }

    @Transactional
    public ForgotPasswordResponse forgotPassword(ForgotPasswordRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        AppUser user = users.findByEmailIgnoreCase(normalizedEmail).orElse(null);
        if (user == null || !"ACTIVE".equals(user.getStatus())) {
            return new ForgotPasswordResponse(GENERIC_FORGOT_MESSAGE, null, null);
        }

        Instant now = Instant.now();
        resetTokens.invalidateActiveTokensForUser(user.getId(), now);

        String rawToken = TokenHashUtil.generateRawToken();
        String tokenHash = TokenHashUtil.sha256Hex(rawToken);
        PasswordResetToken resetToken = new PasswordResetToken(user.getId(), tokenHash, now.plus(30, ChronoUnit.MINUTES));
        resetTokens.save(resetToken);

        String resetUrl = emailService.sendResetInstructions(user.getEmail(), rawToken);
        if (exposeDevResetToken) {
            return new ForgotPasswordResponse(GENERIC_FORGOT_MESSAGE, rawToken, resetUrl);
        }
        return new ForgotPasswordResponse(GENERIC_FORGOT_MESSAGE, null, null);
    }

    @Transactional
    public MessageResponse resetPassword(ResetPasswordRequest request) {
        PasswordPolicy.validate(request.password(), request.confirmPassword());
        String tokenHash = TokenHashUtil.sha256Hex(request.token().trim());
        PasswordResetToken resetToken = resetTokens.findByTokenHash(tokenHash)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired password reset token."));

        if (resetToken.getUsedAt() != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This password reset token has already been used.");
        }
        if (resetToken.getExpiresAt().isBefore(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This password reset token has expired.");
        }

        AppUser user = users.findById(resetToken.getUserId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired password reset token."));

        user.setPasswordHash(passwordEncoder.encode(request.password()));
        users.save(user);

        resetToken.markUsed();
        resetTokens.save(resetToken);

        sessions.revokeAllForUser(user.getId(), Instant.now());
        return new MessageResponse("Password has been reset. You can now sign in.");
    }

    @Transactional(readOnly = true)
    public CurrentUserResponse currentUser(Jwt jwt) {
        if (jwt == null || jwt.getSubject() == null || jwt.getSubject().isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required.");
        }
        AppUser user = users.findByIdentitySubject(jwt.getSubject())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User account not found."));
        if (!"ACTIVE".equals(user.getStatus())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This account is disabled.");
        }

        UUID claimedOrgId = parseUuidOrNull(jwt.getClaimAsString("organization_id"));
        WorkspaceSummary workspace = resolveWorkspace(user.getId(), claimedOrgId);
        return new CurrentUserResponse(
            user.getIdentitySubject(),
            user.getId(),
            user.getEmail(),
            user.getFirstName(),
            user.getLastName(),
            user.getDisplayName(),
            user.getJobTitle(),
            user.getPhone(),
            user.isOnboardingCompleted(),
            workspace
        );
    }

    public WorkspaceSummary resolveWorkspace(UUID userId, UUID preferredOrganizationId) {
        List<OrganizationMembership> active = memberships.findActiveByUserId(userId);
        if (active.isEmpty()) return null;

        OrganizationMembership selected = active.stream()
            .filter(m -> preferredOrganizationId != null && preferredOrganizationId.equals(m.getOrganizationId()))
            .findFirst()
            .orElse(active.get(0));

        Organization org = organizations.findById(selected.getOrganizationId()).orElse(null);
        if (org == null || !"ACTIVE".equals(org.getStatus())) return null;

        return new WorkspaceSummary(
            org.getId(),
            org.getName(),
            org.getSlug(),
            org.getWebsite(),
            org.getIndustry(),
            org.getCompanySize(),
            selected.getRole()
        );
    }

    public static UserSummary toUserSummary(AppUser user) {
        return new UserSummary(
            user.getId(),
            user.getIdentitySubject(),
            user.getEmail(),
            user.getFirstName(),
            user.getLastName(),
            user.getDisplayName(),
            user.getJobTitle(),
            user.getPhone(),
            user.isOnboardingCompleted()
        );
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
