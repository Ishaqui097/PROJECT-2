package com.forza.crm.auth;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;
import com.forza.crm.user.AppUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthTokenService {
    private final Optional<JwtEncoder> jwtEncoder;
    private final AuthSessionRepository sessions;
    private final String issuer;

    public AuthTokenService(
        Optional<JwtEncoder> jwtEncoder,
        AuthSessionRepository sessions,
        @Value("${app.security.local-issuer:forza-crm-local}") String issuer
    ) {
        this.jwtEncoder = jwtEncoder;
        this.sessions = sessions;
        this.issuer = issuer;
    }

    public IssuedToken issueSessionToken(AppUser user, UUID organizationId, boolean rememberMe, UUID existingSessionId) {
        JwtEncoder encoder = jwtEncoder.orElseThrow(() ->
            new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Token signing is not configured on this server.")
        );
        Instant now = Instant.now();
        Instant expiresAt = rememberMe ? now.plus(30, ChronoUnit.DAYS) : now.plus(12, ChronoUnit.HOURS);

        UUID sessionId;
        if (existingSessionId != null) {
            AuthSession session = sessions.findActiveById(existingSessionId, now).orElse(null);
            if (session != null) {
                session.setOrganizationId(organizationId);
                sessions.save(session);
                sessionId = session.getId();
            } else {
                sessionId = createSession(user.getId(), organizationId, rememberMe, expiresAt);
            }
        } else {
            sessionId = createSession(user.getId(), organizationId, rememberMe, expiresAt);
        }

        JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
            .issuer(issuer)
            .subject(user.getIdentitySubject())
            .issuedAt(now)
            .expiresAt(expiresAt)
            .claim("sid", sessionId.toString())
            .claim("onboarding_completed", user.isOnboardingCompleted());
        if (organizationId != null) {
            claims.claim("organization_id", organizationId.toString());
        }
        Jwt token = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims.build()));
        return new IssuedToken(token.getTokenValue(), expiresAt, sessionId);
    }

    private UUID createSession(UUID userId, UUID organizationId, boolean rememberMe, Instant expiresAt) {
        AuthSession session = new AuthSession(UUID.randomUUID(), userId, organizationId, rememberMe, expiresAt);
        sessions.save(session);
        return session.getId();
    }

    public void revokeSession(Jwt jwt) {
        if (jwt == null) return;
        String sid = jwt.getClaimAsString("sid");
        if (sid == null || sid.isBlank()) return;
        try {
            UUID sessionId = UUID.fromString(sid);
            sessions.findById(sessionId).ifPresent(session -> {
                session.revoke();
                sessions.save(session);
            });
        } catch (IllegalArgumentException ignored) {
            // Ignore malformed sid during logout.
        }
    }

    public record IssuedToken(String accessToken, Instant expiresAt, UUID sessionId) {}
}
