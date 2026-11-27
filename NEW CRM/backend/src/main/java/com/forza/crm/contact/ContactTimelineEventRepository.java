package com.forza.crm.contact;

import java.util.List;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface ContactTimelineEventRepository extends Repository<ContactTimelineEvent, UUID> {
    List<ContactTimelineEvent> findTop50ByOrganizationIdAndContactIdOrderByCreatedAtDesc(UUID organizationId, UUID contactId);
    ContactTimelineEvent save(ContactTimelineEvent event);
}
