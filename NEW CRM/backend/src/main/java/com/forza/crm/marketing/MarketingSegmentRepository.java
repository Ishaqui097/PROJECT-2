package com.forza.crm.marketing;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MarketingSegmentRepository extends JpaRepository<MarketingSegment, UUID> {
    List<MarketingSegment> findByOrganizationIdOrderByUpdatedAtDesc(UUID organizationId);
    Optional<MarketingSegment> findByIdAndOrganizationId(UUID id, UUID organizationId);
}
