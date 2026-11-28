package com.forza.crm.marketing;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MarketingBrandAssetRepository extends JpaRepository<MarketingBrandAsset, UUID> {
    List<MarketingBrandAsset> findByOrganizationIdOrderByCreatedAtDesc(UUID organizationId);
    Optional<MarketingBrandAsset> findByIdAndOrganizationId(UUID id, UUID organizationId);
}
