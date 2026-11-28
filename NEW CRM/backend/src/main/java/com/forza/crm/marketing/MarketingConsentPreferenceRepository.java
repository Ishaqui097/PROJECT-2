package com.forza.crm.marketing;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MarketingConsentPreferenceRepository extends JpaRepository<MarketingConsentPreference, UUID> {
    List<MarketingConsentPreference> findByOrganizationIdOrderByUpdatedAtDesc(UUID organizationId);
    Optional<MarketingConsentPreference> findFirstByOrganizationIdAndEmailIgnoreCase(UUID organizationId, String email);
    Optional<MarketingConsentPreference> findFirstByOrganizationIdAndPhone(UUID organizationId, String phone);
    Optional<MarketingConsentPreference> findByIdAndOrganizationId(UUID id, UUID organizationId);
}
