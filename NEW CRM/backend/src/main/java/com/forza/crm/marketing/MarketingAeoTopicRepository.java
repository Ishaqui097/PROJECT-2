package com.forza.crm.marketing;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MarketingAeoTopicRepository extends JpaRepository<MarketingAeoTopic, UUID> {
    List<MarketingAeoTopic> findByOrganizationIdOrderByUpdatedAtDesc(UUID organizationId);
    Optional<MarketingAeoTopic> findByIdAndOrganizationId(UUID id, UUID organizationId);
}
