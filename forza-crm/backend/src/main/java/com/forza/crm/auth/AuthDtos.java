package com.forza.crm.auth;

import java.time.Instant;
import java.util.UUID;
import com.forza.crm.company.CompanySize;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDtos {
    private AuthDtos() {}

    public record SignupRequest(
        @NotBlank(message = "First name is required.") @Size(max = 100) String firstName,
        @NotBlank(message = "Last name is required.") @Size(max = 100) String lastName,
        @NotBlank(message = "Work email is required.") @Email(message = "Enter a valid email address.") @Size(max = 320) String email,
        @NotBlank(message = "Password is required.") @Size(min = 8, max = 128) String password,
        @NotBlank(message = "Please confirm your password.") @Size(max = 128) String confirmPassword
    ) {}

    public record LoginRequest(
        @NotBlank(message = "Email is required.") @Email(message = "Enter a valid email address.") String email,
        @NotBlank(message = "Password is required.") String password,
        boolean rememberMe
    ) {}

    public record ForgotPasswordRequest(
        @NotBlank(message = "Email is required.") @Email(message = "Enter a valid email address.") String email
    ) {}

    public record ResetPasswordRequest(
        @NotBlank(message = "Reset token is required.") String token,
        @NotBlank(message = "New password is required.") @Size(min = 8, max = 128) String password,
        @NotBlank(message = "Please confirm your new password.") @Size(max = 128) String confirmPassword
    ) {}

    public record UserSummary(
        UUID id,
        String subject,
        String email,
        String firstName,
        String lastName,
        String displayName,
        String jobTitle,
        String phone,
        boolean onboardingCompleted
    ) {}

    public record WorkspaceSummary(
        UUID id,
        String name,
        String slug,
        String website,
        String industry,
        CompanySize companySize,
        String role
    ) {}

    public record AuthSessionResponse(
        String accessToken,
        Instant expiresAt,
        UserSummary user,
        WorkspaceSummary organization
    ) {}

    public record CurrentUserResponse(
        String subject,
        UUID userId,
        String email,
        String firstName,
        String lastName,
        String displayName,
        String jobTitle,
        String phone,
        boolean onboardingCompleted,
        WorkspaceSummary organization
    ) {}

    public record ForgotPasswordResponse(
        String message,
        String devResetToken,
        String devResetUrl
    ) {}

    public record MessageResponse(String message) {}
}
