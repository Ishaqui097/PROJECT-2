package com.forza.crm.marketing;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MarketingAdCampaignRepository extends JpaRepository<MarketingAdCampaign, UUID> {
    List<MarketingAdCampaign> findByOrganizationIdOrderByUpdatedAtDesc(UUID organizationId);
    Optional<MarketingAdCampaign> findByIdAndOrganizationId(UUID id, UUID organizationId);
}
