package com.forza.crm.ai;

import com.forza.crm.ai.AiDtos.AiChatRequest;
import com.forza.crm.ai.AiDtos.AiChatResponse;
import com.forza.crm.ai.AiDtos.AiStatusResponse;
import com.forza.crm.security.TenantAccessService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1/ai")
public class AiController {
    private final AiAssistantService aiService;
    private final TenantAccessService tenantAccess;

    public AiController(AiAssistantService aiService, TenantAccessService tenantAccess) {
        this.aiService = aiService;
        this.tenantAccess = tenantAccess;
    }

    @GetMapping("/status")
    public AiStatusResponse status(@AuthenticationPrincipal Jwt jwt) {
        tenantAccess.require(jwt);
        return aiService.status();
    }

    @PostMapping("/chat")
    public AiChatResponse chat(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody AiChatRequest request) {
        return aiService.chat(tenantAccess.require(jwt), request);
    }
}
