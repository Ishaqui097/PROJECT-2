package com.forza.crm.marketing;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MarketingEmailCampaignRepository extends JpaRepository<MarketingEmailCampaign, UUID> {
    List<MarketingEmailCampaign> findByOrganizationIdOrderByUpdatedAtDesc(UUID organizationId);
    Optional<MarketingEmailCampaign> findByIdAndOrganizationId(UUID id, UUID organizationId);
}
