package com.forza.crm.marketing;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MarketingLeadScoreHistoryRepository extends JpaRepository<MarketingLeadScoreHistory, UUID> {
    List<MarketingLeadScoreHistory> findTop50ByOrganizationIdOrderByCreatedAtDesc(UUID organizationId);
    List<MarketingLeadScoreHistory> findByOrganizationIdAndLeadIdOrderByCreatedAtDesc(UUID organizationId, UUID leadId);
}
