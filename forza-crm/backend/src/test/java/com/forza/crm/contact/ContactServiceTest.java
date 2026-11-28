package com.forza.crm.contact;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.AdditionalAnswers.returnsFirstArg;

import java.util.Optional;
import java.util.UUID;
import com.forza.crm.common.PageableFactory;
import com.forza.crm.company.Company;
import com.forza.crm.company.CompanyRepository;
import com.forza.crm.company.CompanySize;
import com.forza.crm.company.CompanyStatus;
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
class ContactServiceTest {
    @Mock ContactRepository contacts;
    @Mock CompanyRepository companies;
    @Mock OrganizationMembershipRepository memberships;
    @Mock ContactTimelineEventRepository timelineEvents;
    @Mock TenantAccessService tenantAccess;
    ContactService service;
    UUID organizationId;
    TenantContext tenant;

    @BeforeEach void setUp() {
        organizationId = UUID.randomUUID();
        tenant = new TenantContext(organizationId, "member-1", "MEMBER");
        service = new ContactService(contacts, companies, memberships, timelineEvents, new PageableFactory(), tenantAccess);
    }

    @Test void createsContactWithCompanyAndVerifiedOwnerInSameOrganization() {
        UUID companyId = UUID.randomUUID();
        Company company = new Company(companyId, organizationId, "Northwind", null, "Technology", CompanySize.SMALL,
            "Pune", null, "India", null, CompanyStatus.ACTIVE);
        when(companies.findByIdAndOrganizationId(companyId, organizationId)).thenReturn(Optional.of(company));
        when(memberships.existsActiveMembership(organizationId, "member-1")).thenReturn(true);
        when(contacts.save(any(Contact.class))).thenAnswer(returnsFirstArg());
        ContactRequest request = new ContactRequest("Riya", "Shah", "riya@example.test", null, "Director",
            "Referral", ContactStatus.ACTIVE, null, companyId, "member-1");

        ContactResponse created = service.create(tenant, request);

        assertThat(created.fullName()).isEqualTo("Riya Shah");
        assertThat(created.companyId()).isEqualTo(companyId);
        assertThat(created.assignedUserSubject()).isEqualTo("member-1");
        verify(tenantAccess).requireWrite(tenant);
    }

    @Test void rejectsAssociationToCompanyOutsideTheOrganization() {
        UUID companyId = UUID.randomUUID();
        when(companies.findByIdAndOrganizationId(companyId, organizationId)).thenReturn(Optional.empty());
        ContactRequest request = new ContactRequest("Riya", "Shah", null, null, null, null,
            ContactStatus.ACTIVE, null, companyId, null);

        assertThatThrownBy(() -> service.create(tenant, request))
            .isInstanceOfSatisfying(ResponseStatusException.class,
                exception -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test void rejectsAssignmentToNonMember() {
        when(memberships.existsActiveMembership(organizationId, "other-user")).thenReturn(false);
        ContactRequest request = new ContactRequest("Riya", "Shah", null, null, null, null,
            ContactStatus.ACTIVE, null, null, "other-user");

        assertThatThrownBy(() -> service.create(tenant, request))
            .isInstanceOfSatisfying(ResponseStatusException.class,
                exception -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test void rejectsDuplicateEmailWithinOrganization() {
        when(contacts.existsByOrganizationIdAndEmailIgnoreCase(organizationId, "riya@example.test")).thenReturn(true);
        ContactRequest request = new ContactRequest("Riya", "Shah", "riya@example.test", null, null, null,
            ContactStatus.ACTIVE, null, null, null);

        assertThatThrownBy(() -> service.create(tenant, request))
            .isInstanceOfSatisfying(ResponseStatusException.class,
                exception -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
    }
}
