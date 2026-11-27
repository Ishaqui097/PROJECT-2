package com.forza.crm.onboarding;

import com.forza.crm.company.CompanySize;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class OnboardingDtos {
    private OnboardingDtos() {}

    public record CompleteOnboardingRequest(
        @NotBlank(message = "First name is required.") @Size(max = 100) String firstName,
        @NotBlank(message = "Last name is required.") @Size(max = 100) String lastName,
        @Size(max = 120) String jobTitle,
        @NotBlank(message = "Phone number is required.") @Size(max = 40) String phone,
        @NotBlank(message = "Workspace / company name is required.") @Size(max = 160) String workspaceName,
        @NotBlank(message = "Workspace identifier is required.")
        @Size(max = 80)
        @Pattern(
            regexp = "^[a-z0-9]+(-[a-z0-9]+)*$",
            message = "Workspace identifier may only contain lowercase letters, numbers, and hyphens."
        )
        String workspaceSlug,
        @NotBlank(message = "Company website is required.") @Size(max = 400) String website,
        CompanySize companySize,
        @Size(max = 120) String industry
    ) {}

    public record SlugAvailabilityResponse(String slug, boolean available) {}
}
