package com.forza.crm.session;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/session")
public class SessionController {
    private final SessionService sessionService;
    public SessionController(SessionService sessionService) { this.sessionService = sessionService; }
    @GetMapping public SessionResponse current(@AuthenticationPrincipal Jwt jwt) {
        return sessionService.currentSession(jwt.getSubject(), jwt.getClaimAsString("organization_id"));
    }
}
