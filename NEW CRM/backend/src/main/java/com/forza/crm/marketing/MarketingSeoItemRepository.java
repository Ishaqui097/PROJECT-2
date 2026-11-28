package com.forza.crm.marketing;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MarketingSeoItemRepository extends JpaRepository<MarketingSeoItem, UUID> {
    List<MarketingSeoItem> findByOrganizationIdOrderByUpdatedAtDesc(UUID organizationId);
    Optional<MarketingSeoItem> findByIdAndOrganizationId(UUID id, UUID organizationId);
}
