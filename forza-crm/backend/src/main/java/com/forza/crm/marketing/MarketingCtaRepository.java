package com.forza.crm.marketing;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MarketingCtaRepository extends JpaRepository<MarketingCta, UUID> {
    List<MarketingCta> findByOrganizationIdOrderByUpdatedAtDesc(UUID organizationId);
    Optional<MarketingCta> findByIdAndOrganizationId(UUID id, UUID organizationId);
    Optional<MarketingCta> findByOrganizationIdAndEmbedSlug(UUID organizationId, String embedSlug);
}
