package com.forza.crm.lead;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;
import com.forza.crm.common.PageableFactory;
import com.forza.crm.company.Company;
import com.forza.crm.company.CompanyRepository;
import com.forza.crm.contact.Contact;
import com.forza.crm.contact.ContactRepository;
import com.forza.crm.contact.ContactTimelineEvent;
import com.forza.crm.contact.ContactTimelineEventRepository;
import com.forza.crm.organization.OrganizationMembershipRepository;
import com.forza.crm.security.TenantAccessService;
import com.forza.crm.security.TenantContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class LeadServiceTest {
    @Mock LeadRepository leads;
    @Mock CompanyRepository companies;
    @Mock ContactRepository contacts;
    @Mock ContactTimelineEventRepository timelineEvents;
    @Mock OrganizationMembershipRepository memberships;
    @Mock TenantAccessService tenantAccess;

    LeadService service;
    UUID organizationId;
    TenantContext tenant;

    @BeforeEach
    void setUp() {
        organizationId = UUID.randomUUID();
        tenant = new TenantContext(organizationId, "owner-1", "OWNER");
        service = new LeadService(leads, companies, contacts, timelineEvents, memberships, new PageableFactory(), tenantAccess);
    }

    @Test
    void createsLeadWithAutoComputedScoreAndDefaultOwner() {
        when(memberships.existsActiveMembership(organizationId, "owner-1")).thenReturn(true);
        when(leads.save(any(Lead.class))).thenAnswer(returnsFirstArg());

        LeadRequest request = new LeadRequest(
            "Meera", "Nair", "meera@acme.test", "+91 9876543210", "VP Sales",
            null, "Acme Corp", "Website", LeadStatus.NEW, LeadPriority.HIGH, null, "Inbound demo", null
        );
        LeadResponse response = service.create(tenant, request);

        assertThat(response.fullName()).isEqualTo("Meera Nair");
        assertThat(response.score()).isEqualTo(100);
        assertThat(response.ownerSubject()).isEqualTo("owner-1");
        verify(tenantAccess).requireWrite(tenant);
    }

    @Test
    void rejectsDuplicateLeadEmailWithinOrganization() {
        when(leads.existsByOrganizationIdAndEmailIgnoreCase(organizationId, "meera@acme.test")).thenReturn(true);

        LeadRequest request = new LeadRequest(
            "Meera", "Nair", "meera@acme.test", null, null,
            null, null, null, LeadStatus.NEW, LeadPriority.MEDIUM, null, null, null
        );
        assertThatThrownBy(() -> service.create(tenant, request))
            .isInstanceOfSatisfying(ResponseStatusException.class,
                ex -> assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void convertsQualifiedLeadIntoNewCompanyAndContact() {
        UUID leadId = UUID.randomUUID();
        Lead lead = new Lead(
            leadId, organizationId, null, "Meera", "Nair", "meera@acme.test",
            "+91 9876543210", "VP Sales", "Acme Corp", "Website",
            LeadStatus.QUALIFIED, LeadPriority.HIGH, 90, "Ready to buy", "owner-1"
        );
        when(leads.findByIdAndOrganizationId(leadId, organizationId)).thenReturn(Optional.of(lead));
        when(companies.findFirstByOrganizationIdAndNameIgnoreCase(organizationId, "Acme Corp")).thenReturn(Optional.empty());
        when(companies.save(any(Company.class))).thenAnswer(returnsFirstArg());
        when(contacts.findFirstByOrganizationIdAndEmailIgnoreCase(organizationId, "meera@acme.test")).thenReturn(Optional.empty());
        when(contacts.save(any(Contact.class))).thenAnswer(returnsFirstArg());
        when(leads.save(any(Lead.class))).thenAnswer(returnsFirstArg());

        LeadConvertResponse converted = service.convert(tenant, leadId, new LeadConvertRequest(null, true, null));

        assertThat(converted.createdNewCompany()).isTrue();
        assertThat(converted.createdNewContact()).isTrue();
        assertThat(converted.lead().status()).isEqualTo(LeadStatus.CONVERTED);
        verify(timelineEvents).save(any(ContactTimelineEvent.class));
    }
}
