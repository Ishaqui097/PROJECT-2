package com.forza.crm.marketing;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MarketingCampaignMemberRepository extends JpaRepository<MarketingCampaignMember, UUID> {
    List<MarketingCampaignMember> findByOrganizationIdOrderByCreatedAtDesc(UUID organizationId);
    List<MarketingCampaignMember> findByOrganizationIdAndCampaignId(UUID organizationId, UUID campaignId);
}
