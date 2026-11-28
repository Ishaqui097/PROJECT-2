package com.forza.crm.marketing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import com.forza.crm.marketing.MarketingDtos.BrandConsistencyRequest;
import com.forza.crm.marketing.MarketingDtos.BrandConsistencyResponse;
import com.forza.crm.security.TenantContext;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MarketingHubServiceTest {
    @Mock MarketingCampaignRepository campaigns;
    @Mock MarketingCampaignMemberRepository members;
    @Mock MarketingBrandProfileRepository brandProfiles;
    @Mock MarketingBrandAssetRepository brandAssets;
    @Mock MarketingEmailCampaignRepository emailCampaigns;
    @Mock MarketingSmsCampaignRepository smsCampaigns;
    @Mock MarketingAdCampaignRepository adCampaigns;
    @Mock MarketingEventRegistrationRepository eventRegistrations;
    @Mock MarketingCtaRepository ctas;
    @Mock MarketingBuyerIntentSignalRepository intentSignals;
    @Mock com.forza.crm.deal.DealRepository deals;
    @Mock com.forza.crm.lead.LeadRepository leads;

    @Test
    void brandConsistencyDetectsForbiddenTermsAndMissingBrandMention() {
        UUID orgId = UUID.randomUUID();
        TenantContext tenant = new TenantContext(orgId, "user-1", "OWNER");
        MarketingCoreService service = new MarketingCoreService(
            campaigns, members, brandProfiles, brandAssets, emailCampaigns, smsCampaigns,
            adCampaigns, eventRegistrations, ctas, intentSignals, deals, leads
        );

        MarketingBrandProfile profile = new MarketingBrandProfile(
            UUID.randomUUID(), orgId, "FORZA CRM", "AI-native revenue", "#147d68", "#172733",
            null, "Clear and authoritative", "RevOps teams", null, null, "cheap, spam", true, "user-1"
        );
        when(brandProfiles.findFirstByOrganizationIdOrderByUpdatedAtDesc(orgId)).thenReturn(Optional.of(profile));

        BrandConsistencyResponse res = service.checkBrandConsistency(
            tenant,
            new BrandConsistencyRequest("Get our cheap tool today!")
        );

        assertThat(res.compliant()).isFalse();
        assertThat(res.violations()).anyMatch(v -> v.contains("cheap"));
        assertThat(res.score()).isLessThan(100);
    }
}
