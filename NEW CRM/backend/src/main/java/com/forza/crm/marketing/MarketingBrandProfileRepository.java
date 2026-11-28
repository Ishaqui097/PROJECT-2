package com.forza.crm.marketing;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MarketingBrandProfileRepository extends JpaRepository<MarketingBrandProfile, UUID> {
    Optional<MarketingBrandProfile> findFirstByOrganizationIdOrderByUpdatedAtDesc(UUID organizationId);
}
