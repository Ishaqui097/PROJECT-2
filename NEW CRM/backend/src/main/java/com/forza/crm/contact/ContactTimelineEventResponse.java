package com.forza.crm.contact;

import java.time.Instant;
import java.util.UUID;

public record ContactTimelineEventResponse(
    UUID id,
    String eventType,
    String summary,
    String actorSubject,
    Instant createdAt
) {
    public static ContactTimelineEventResponse from(ContactTimelineEvent event) {
        return new ContactTimelineEventResponse(
            event.getId(),
            event.getEventType(),
            event.getSummary(),
            event.getActorSubject(),
            event.getCreatedAt()
        );
    }
}
