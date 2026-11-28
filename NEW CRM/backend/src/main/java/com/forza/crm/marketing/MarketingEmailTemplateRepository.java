package com.forza.crm.marketing;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MarketingEmailTemplateRepository extends JpaRepository<MarketingEmailTemplate, UUID> {
    List<MarketingEmailTemplate> findByOrganizationIdOrderByUpdatedAtDesc(UUID organizationId);
    Optional<MarketingEmailTemplate> findByIdAndOrganizationId(UUID id, UUID organizationId);
}
