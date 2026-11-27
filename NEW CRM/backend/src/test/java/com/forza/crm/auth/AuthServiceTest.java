package com.forza.crm.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import com.forza.crm.auth.AuthDtos.AuthSessionResponse;
import com.forza.crm.auth.AuthDtos.ForgotPasswordRequest;
import com.forza.crm.auth.AuthDtos.ForgotPasswordResponse;
import com.forza.crm.auth.AuthDtos.LoginRequest;
import com.forza.crm.auth.AuthDtos.ResetPasswordRequest;
import com.forza.crm.auth.AuthDtos.SignupRequest;
import com.forza.crm.organization.OrganizationMembershipRepository;
import com.forza.crm.organization.OrganizationRepository;
import com.forza.crm.user.AppUser;
import com.forza.crm.user.AppUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @Mock AppUserRepository users;
    @Mock OrganizationRepository organizations;
    @Mock OrganizationMembershipRepository memberships;
    @Mock PasswordResetTokenRepository resetTokens;
    @Mock AuthSessionRepository sessions;
    @Mock AuthTokenService tokenService;
    @Mock PasswordResetEmailService emailService;

    PasswordEncoder passwordEncoder;
    AuthService service;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        service = new AuthService(
            users,
            organizations,
            memberships,
            resetTokens,
            sessions,
            passwordEncoder,
            tokenService,
            emailService,
            true
        );
    }

    @Test
    void signupCreatesUserWithBCryptHashAndIssuesToken() {
        when(users.existsByEmailIgnoreCase("aarav@acme.test")).thenReturn(false);
        when(tokenService.issueSessionToken(any(AppUser.class), eq(null), eq(false), eq(null)))
            .thenReturn(new AuthTokenService.IssuedToken("jwt-token", Instant.now().plusSeconds(3600), UUID.randomUUID()));

        AuthSessionResponse response = service.signup(
            new SignupRequest("Aarav", "Sharma", "Aarav@Acme.test", "StrongPass1!", "StrongPass1!")
        );

        ArgumentCaptor<AppUser> userCaptor = ArgumentCaptor.forClass(AppUser.class);
        verify(users).save(userCaptor.capture());
        AppUser saved = userCaptor.getValue();
        assertThat(saved.getEmail()).isEqualTo("aarav@acme.test");
        assertThat(saved.getPasswordHash()).isNotEqualTo("StrongPass1!");
        assertThat(passwordEncoder.matches("StrongPass1!", saved.getPasswordHash())).isTrue();
        assertThat(saved.isOnboardingCompleted()).isFalse();
        assertThat(response.accessToken()).isEqualTo("jwt-token");
        assertThat(response.organization()).isNull();
    }

    @Test
    void signupRejectsDuplicateEmail() {
        when(users.existsByEmailIgnoreCase("aarav@acme.test")).thenReturn(true);

        assertThatThrownBy(() ->
            service.signup(new SignupRequest("Aarav", "Sharma", "aarav@acme.test", "StrongPass1!", "StrongPass1!"))
        )
            .isInstanceOf(ResponseStatusException.class)
            .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
            .isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void signupRejectsWeakOrMismatchedPassword() {
        assertThatThrownBy(() ->
            service.signup(new SignupRequest("Aarav", "Sharma", "aarav@acme.test", "weak", "weak"))
        ).isInstanceOf(ResponseStatusException.class);

        assertThatThrownBy(() ->
            service.signup(new SignupRequest("Aarav", "Sharma", "aarav@acme.test", "StrongPass1!", "Different1!"))
        ).isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void loginAuthenticatesValidCredentialsAndRejectsInvalid() {
        AppUser user = new AppUser(
            UUID.randomUUID(),
            "sub-1",
            "aarav@acme.test",
            "Aarav",
            "Sharma",
            passwordEncoder.encode("StrongPass1!")
        );
        when(users.findByEmailIgnoreCase("aarav@acme.test")).thenReturn(Optional.of(user));
        when(memberships.findActiveByUserId(user.getId())).thenReturn(List.of());
        when(tokenService.issueSessionToken(eq(user), eq(null), eq(true), eq(null)))
            .thenReturn(new AuthTokenService.IssuedToken("login-jwt", Instant.now().plus(30, ChronoUnit.DAYS), UUID.randomUUID()));

        AuthSessionResponse response = service.login(new LoginRequest("aarav@acme.test", "StrongPass1!", true));
        assertThat(response.accessToken()).isEqualTo("login-jwt");

        assertThatThrownBy(() -> service.login(new LoginRequest("aarav@acme.test", "WrongPass1!", false)))
            .isInstanceOf(ResponseStatusException.class)
            .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
            .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void forgotPasswordDoesNotRevealUnknownEmail() {
        when(users.findByEmailIgnoreCase("unknown@acme.test")).thenReturn(Optional.empty());
        ForgotPasswordResponse response = service.forgotPassword(new ForgotPasswordRequest("unknown@acme.test"));
        assertThat(response.devResetToken()).isNull();
        assertThat(response.message()).contains("If an account exists");
    }

    @Test
    void resetPasswordRejectsExpiredAndUsedTokensAndAllowsSingleUse() {
        UUID userId = UUID.randomUUID();
        AppUser user = new AppUser(userId, "sub-1", "aarav@acme.test", "Aarav", "Sharma", passwordEncoder.encode("OldPass1!"));
        String raw = "valid-reset-token";
        String hash = TokenHashUtil.sha256Hex(raw);
        PasswordResetToken token = new PasswordResetToken(userId, hash, Instant.now().plus(15, ChronoUnit.MINUTES));

        when(resetTokens.findByTokenHash(hash)).thenReturn(Optional.of(token));
        when(users.findById(userId)).thenReturn(Optional.of(user));

        service.resetPassword(new ResetPasswordRequest(raw, "NewStrong1!", "NewStrong1!"));
        assertThat(passwordEncoder.matches("NewStrong1!", user.getPasswordHash())).isTrue();
        assertThat(token.getUsedAt()).isNotNull();
        verify(sessions).revokeAllForUser(eq(userId), any(Instant.class));

        // Second use of the same token must fail
        assertThatThrownBy(() -> service.resetPassword(new ResetPasswordRequest(raw, "Another1!", "Another1!")))
            .isInstanceOf(ResponseStatusException.class)
            .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
            .isEqualTo(HttpStatus.BAD_REQUEST);

        // Expired token must fail
        PasswordResetToken expired = new PasswordResetToken(userId, "expired-hash", Instant.now().minus(1, ChronoUnit.MINUTES));
        when(resetTokens.findByTokenHash(TokenHashUtil.sha256Hex("expired-raw"))).thenReturn(Optional.of(expired));
        assertThatThrownBy(() -> service.resetPassword(new ResetPasswordRequest("expired-raw", "Another1!", "Another1!")))
            .isInstanceOf(ResponseStatusException.class);
    }
}
