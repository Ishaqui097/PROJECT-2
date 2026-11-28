package com.forza.crm.marketing;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MarketingLeadScoringRuleRepository extends JpaRepository<MarketingLeadScoringRule, UUID> {
    List<MarketingLeadScoringRule> findByOrganizationIdOrderByCreatedAtAsc(UUID organizationId);
    List<MarketingLeadScoringRule> findByOrganizationIdAndActiveTrue(UUID organizationId);
    Optional<MarketingLeadScoringRule> findByIdAndOrganizationId(UUID id, UUID organizationId);
}
