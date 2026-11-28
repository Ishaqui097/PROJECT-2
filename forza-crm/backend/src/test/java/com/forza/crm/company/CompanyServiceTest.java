package com.forza.crm.company;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;
import com.forza.crm.common.PageableFactory;
import com.forza.crm.contact.Contact;
import com.forza.crm.contact.ContactRepository;
import com.forza.crm.contact.ContactResponse;
import com.forza.crm.contact.ContactStatus;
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
class CompanyServiceTest {
    @Mock CompanyRepository companies;
    @Mock ContactRepository contacts;
    @Mock OrganizationMembershipRepository memberships;
    @Mock ContactTimelineEventRepository timelineEvents;
    @Mock TenantAccessService tenantAccess;
    CompanyService service;
    UUID organizationId;
    TenantContext tenant;

    @BeforeEach void setUp() {
        service = new CompanyService(companies, contacts, memberships, timelineEvents, new PageableFactory(), tenantAccess);
        organizationId = UUID.randomUUID();
        tenant = new TenantContext(organizationId, "owner-1", "OWNER");
    }

    @Test void preventsDeletingCompanyThatStillHasContacts() {
        UUID companyId = UUID.randomUUID();
        Company company = new Company(companyId, organizationId, "Northwind", null, null, null,
            null, null, null, null, CompanyStatus.ACTIVE);
        when(companies.findByIdAndOrganizationId(companyId, organizationId)).thenReturn(Optional.of(company));
        when(contacts.existsByOrganizationIdAndCompany_Id(organizationId, companyId)).thenReturn(true);

        assertThatThrownBy(() -> service.delete(tenant, companyId))
            .isInstanceOfSatisfying(ResponseStatusException.class,
                exception -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
        verify(tenantAccess).requireManager(tenant);
    }

    @Test void associatesAndRemovesContactAssociationWithinSameOrganization() {
        UUID companyId = UUID.randomUUID();
        UUID contactId = UUID.randomUUID();
        Company company = new Company(companyId, organizationId, "Northwind", null, null, null,
            null, null, null, null, CompanyStatus.ACTIVE);
        Contact contact = new Contact(contactId, organizationId, "Riya", "Shah", null, null,
            null, null, ContactStatus.ACTIVE, null, null, "owner-1");

        when(companies.findByIdAndOrganizationId(companyId, organizationId)).thenReturn(Optional.of(company));
        when(contacts.findByIdAndOrganizationId(contactId, organizationId)).thenReturn(Optional.of(contact));
        when(contacts.save(any(Contact.class))).thenAnswer(returnsFirstArg());

        ContactResponse linked = service.associateContact(tenant, companyId, contactId);
        assertThat(linked.companyId()).isEqualTo(companyId);
        verify(timelineEvents).save(any(ContactTimelineEvent.class));

        ContactResponse unlinked = service.removeContactAssociation(tenant, companyId, contactId);
        assertThat(unlinked.companyId()).isNull();
    }
}
