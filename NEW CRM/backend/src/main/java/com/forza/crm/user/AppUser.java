package com.forza.crm.user;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "app_users")
public class AppUser {
    @Id
    private UUID id;

    @Column(name = "identity_subject", nullable = false, unique = true)
    private String identitySubject;

    @Column(nullable = false)
    private String email;

    @Column(name = "first_name")
    private String firstName;

    @Column(name = "last_name")
    private String lastName;

    @Column(name = "display_name")
    private String displayName;

    @Column(name = "job_title")
    private String jobTitle;

    private String phone;

    @Column(name = "password_hash")
    private String passwordHash;

    @Column(name = "onboarding_completed", nullable = false)
    private boolean onboardingCompleted;

    @Column(name = "onboarding_completed_at")
    private Instant onboardingCompletedAt;

    @Column(name = "signup_notified_at")
    private Instant signupNotifiedAt;

    @Column(nullable = false)
    private String status = "ACTIVE";

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected AppUser() {}

    public AppUser(UUID id, String identitySubject, String email, String firstName, String lastName, String passwordHash) {
        this.id = id;
        this.identitySubject = identitySubject;
        this.email = email;
        this.firstName = firstName;
        this.lastName = lastName;
        this.displayName = buildDisplayName(firstName, lastName);
        this.passwordHash = passwordHash;
        this.onboardingCompleted = false;
        this.status = "ACTIVE";
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        if (id == null) id = UUID.randomUUID();
        if (createdAt == null) createdAt = now;
        updatedAt = now;
    }

    public void markSignupNotified() {
        if (this.signupNotifiedAt == null) {
            this.signupNotifiedAt = Instant.now();
        }
    }

    public Instant getSignupNotifiedAt() { return signupNotifiedAt; }
    public Instant getCreatedAt() { return createdAt; }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    private static String buildDisplayName(String firstName, String lastName) {
        String first = firstName == null ? "" : firstName.trim();
        String last = lastName == null ? "" : lastName.trim();
        return (first + " " + last).trim();
    }

    public UUID getId() { return id; }
    public String getIdentitySubject() { return identitySubject; }
    public String getEmail() { return email; }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public String getDisplayName() { return displayName; }
    public String getJobTitle() { return jobTitle; }
    public String getPhone() { return phone; }
    public String getPasswordHash() { return passwordHash; }
    public boolean isOnboardingCompleted() { return onboardingCompleted; }
    public Instant getOnboardingCompletedAt() { return onboardingCompletedAt; }
    public String getStatus() { return status; }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public void completeProfileAndOnboarding(String firstName, String lastName, String jobTitle, String phone) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.displayName = buildDisplayName(firstName, lastName);
        this.jobTitle = jobTitle;
        this.phone = phone;
        this.onboardingCompleted = true;
        this.onboardingCompletedAt = Instant.now();
    }
}
