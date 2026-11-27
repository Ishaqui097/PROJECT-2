package com.forza.crm.config;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.http.CacheControl;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.ResponseEntity;

@RestController
@Profile("local")
public class LocalDevelopmentSessionController {
    private final JwtEncoder encoder;
    private final String issuer;
    public LocalDevelopmentSessionController(JwtEncoder encoder, @Value("${app.security.local-issuer}") String issuer) {
        this.encoder = encoder; this.issuer = issuer;
    }

    @PostMapping("/api/dev/session")
    public ResponseEntity<LocalSessionResponse> createLocalSession() {
        Instant now = Instant.now();
        Instant expiresAt = now.plus(30, ChronoUnit.MINUTES);
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer(issuer).subject(LocalDevelopmentBootstrap.SUBJECT)
            .issuedAt(now).expiresAt(expiresAt).claim("organization_id", LocalDevelopmentBootstrap.ORGANIZATION_ID.toString()).build();
        Jwt token = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new LocalSessionResponse(token.getTokenValue(), expiresAt));
    }

    public record LocalSessionResponse(String accessToken, Instant expiresAt) {}
}
