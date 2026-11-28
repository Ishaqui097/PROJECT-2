package com.forza.crm.activity;

import java.time.Instant;
import java.util.UUID;

public record ActivityResponse(
    UUID id,
    ActivityType type,
    String subject,
    String description,
    ActivityStatus status,
    ActivityPriority priority,
    Instant dueAt,
    Instant completedAt,
    boolean overdue,
    String ownerSubject,
    UUID contactId,
    UUID companyId,
    UUID leadId,
    UUID dealId,
    Instant createdAt,
    Instant updatedAt
) {
    public static ActivityResponse from(Activity activity) {
        boolean isOverdue = activity.getDueAt() != null
            && activity.getDueAt().isBefore(Instant.now())
            && (activity.getStatus() == ActivityStatus.OPEN || activity.getStatus() == ActivityStatus.IN_PROGRESS);
        return new ActivityResponse(
            activity.getId(),
            activity.getType(),
            activity.getSubject(),
            activity.getDescription(),
            activity.getStatus(),
            activity.getPriority(),
            activity.getDueAt(),
            activity.getCompletedAt(),
            isOverdue,
            activity.getOwnerSubject(),
            activity.getContactId(),
            activity.getCompanyId(),
            activity.getLeadId(),
            activity.getDealId(),
            activity.getCreatedAt(),
            activity.getUpdatedAt()
        );
    }
}
