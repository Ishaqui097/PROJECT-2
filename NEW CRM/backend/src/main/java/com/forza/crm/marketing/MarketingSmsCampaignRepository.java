package com.forza.crm.marketing;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MarketingSmsCampaignRepository extends JpaRepository<MarketingSmsCampaign, UUID> {
    List<MarketingSmsCampaign> findByOrganizationIdOrderByUpdatedAtDesc(UUID organizationId);
    Optional<MarketingSmsCampaign> findByIdAndOrganizationId(UUID id, UUID organizationId);
}
