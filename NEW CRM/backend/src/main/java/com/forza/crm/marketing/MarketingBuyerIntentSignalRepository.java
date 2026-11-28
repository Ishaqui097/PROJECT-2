package com.forza.crm.marketing;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MarketingBuyerIntentSignalRepository extends JpaRepository<MarketingBuyerIntentSignal, UUID> {
    List<MarketingBuyerIntentSignal> findByOrganizationIdOrderByOccurredAtDesc(UUID organizationId);
    List<MarketingBuyerIntentSignal> findByOrganizationIdAndLeadIdOrderByOccurredAtDesc(UUID organizationId, UUID leadId);
    List<MarketingBuyerIntentSignal> findByOrganizationIdAndCompanyIdOrderByOccurredAtDesc(UUID organizationId, UUID companyId);
}
