package com.forza.crm.onboarding;

import com.forza.crm.auth.AuthDtos.AuthSessionResponse;
import com.forza.crm.auth.AuthDtos.WorkspaceSummary;
import com.forza.crm.onboarding.OnboardingDtos.CompleteOnboardingRequest;
import com.forza.crm.onboarding.OnboardingDtos.SlugAvailabilityResponse;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class OnboardingController {
    private final OnboardingService onboardingService;

    public OnboardingController(OnboardingService onboardingService) {
        this.onboardingService = onboardingService;
    }

    @PostMapping("/onboarding/complete")
    public ResponseEntity<AuthSessionResponse> complete(
        @AuthenticationPrincipal Jwt jwt,
        @Valid @RequestBody CompleteOnboardingRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .cacheControl(CacheControl.noStore())
            .body(onboardingService.completeOnboarding(jwt, request));
    }

    @GetMapping("/onboarding/slug-available")
    public ResponseEntity<SlugAvailabilityResponse> slugAvailable(@RequestParam("slug") String slug) {
        return ResponseEntity.ok(onboardingService.checkSlugAvailability(slug));
    }

    @GetMapping("/workspace/current")
    public ResponseEntity<WorkspaceSummary> currentWorkspace(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(onboardingService.currentWorkspace(jwt));
    }
}
