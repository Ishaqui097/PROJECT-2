package com.forza.crm.marketing;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MarketingIntegrationRepository extends JpaRepository<MarketingIntegration, UUID> {
    List<MarketingIntegration> findByOrganizationIdOrderByCategoryAscDisplayNameAsc(UUID organizationId);
    Optional<MarketingIntegration> findByOrganizationIdAndProviderKey(UUID organizationId, String providerKey);
}
