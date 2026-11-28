package com.forza.crm.marketing;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MarketingEmailDeliveryRepository extends JpaRepository<MarketingEmailDelivery, UUID> {
    List<MarketingEmailDelivery> findByOrganizationIdAndEmailCampaignIdOrderByCreatedAtDesc(UUID organizationId, UUID emailCampaignId);
}
