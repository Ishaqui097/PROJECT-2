package com.forza.crm.marketing;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MarketingSmsDeliveryRepository extends JpaRepository<MarketingSmsDelivery, UUID> {
    List<MarketingSmsDelivery> findByOrganizationIdAndSmsCampaignIdOrderByCreatedAtDesc(UUID organizationId, UUID smsCampaignId);
}
