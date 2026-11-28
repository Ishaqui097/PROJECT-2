package com.forza.crm.marketing;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MarketingEventRegistrationRepository extends JpaRepository<MarketingEventRegistration, UUID> {
    List<MarketingEventRegistration> findByOrganizationIdAndEventIdOrderByCreatedAtDesc(UUID organizationId, UUID eventId);
    List<MarketingEventRegistration> findByOrganizationIdOrderByCreatedAtDesc(UUID organizationId);
    Optional<MarketingEventRegistration> findByIdAndOrganizationId(UUID id, UUID organizationId);
}
