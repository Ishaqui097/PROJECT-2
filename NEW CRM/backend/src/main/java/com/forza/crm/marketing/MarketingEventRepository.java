package com.forza.crm.marketing;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MarketingEventRepository extends JpaRepository<MarketingEvent, UUID> {
    List<MarketingEvent> findByOrganizationIdOrderByStartsAtAsc(UUID organizationId);
    Optional<MarketingEvent> findByIdAndOrganizationId(UUID id, UUID organizationId);
}
