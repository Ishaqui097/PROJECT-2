package com.forza.crm.config;

import java.io.IOException;
import java.time.Instant;
import java.util.UUID;
import com.forza.crm.auth.AuthSessionRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class ActiveSessionFilter extends OncePerRequestFilter {
    private final AuthSessionRepository sessions;

    public ActiveSessionFilter(AuthSessionRepository sessions) {
        this.sessions = sessions;
    }

    @Override
    protected void doFilterInternal(
        HttpServletRequest request,
        HttpServletResponse response,
        FilterChain filterChain
    ) throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof JwtAuthenticationToken jwtAuth) {
            Jwt jwt = jwtAuth.getToken();
            String sid = jwt.getClaimAsString("sid");
            if (sid != null && !sid.isBlank()) {
                boolean active = false;
                try {
                    UUID sessionId = UUID.fromString(sid);
                    active = sessions.findActiveById(sessionId, Instant.now()).isPresent();
                } catch (IllegalArgumentException ignored) {
                    active = false;
                }
                if (!active) {
                    SecurityContextHolder.clearContext();
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    response.setContentType("application/json");
                    response.getWriter().write(
                        "{\"status\":401,\"code\":\"session_invalid\",\"message\":\"Your session has expired or been signed out.\"}"
                    );
                    return;
                }
            }
        }
        filterChain.doFilter(request, response);
    }
}
