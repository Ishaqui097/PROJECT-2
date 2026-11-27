package com.forza.crm.company;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;
import com.forza.crm.common.PageableFactory;
import com.forza.crm.contact.ContactRepository;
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
    @Mock TenantAccessService tenantAccess;
    CompanyService service;
    UUID organizationId;
    TenantContext tenant;

    @BeforeEach void setUp() {
        service = new CompanyService(companies, contacts, new PageableFactory(), tenantAccess);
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
                exception -> org.assertj.core.api.Assertions.assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
        verify(tenantAccess).requireManager(tenant);
    }
}
