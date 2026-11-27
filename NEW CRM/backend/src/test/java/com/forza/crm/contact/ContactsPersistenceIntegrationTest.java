package com.forza.crm.contact;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import com.forza.crm.company.Company;
import com.forza.crm.company.CompanyRepository;
import com.forza.crm.company.CompanySize;
import com.forza.crm.company.CompanyStatus;
import com.forza.crm.common.PageableFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
class ContactsPersistenceIntegrationTest {
    @Container @ServiceConnection
    static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17-alpine");

    @Autowired ContactRepository contacts;
    @Autowired CompanyRepository companies;
    @Autowired JdbcTemplate jdbc;

    private final UUID organizationId = UUID.randomUUID();

    @BeforeEach
    void createOrganization() {
        jdbc.update("insert into organizations (id, name, slug) values (?, ?, ?)", organizationId, "Integration workspace", "test-" + organizationId);
    }

    @Test
    void persistsSearchesAndPaginatesWithinOrganization() {
        Company company = companies.save(new Company(UUID.randomUUID(), organizationId, "Acme Systems", null, "Technology",
            CompanySize.SMALL, "Pune", null, "India", null, CompanyStatus.ACTIVE));
        Contact saved = contacts.save(new Contact(UUID.randomUUID(), organizationId, "Anika", "Shah", "anika@example.test",
            "+91 1234567890", "Operations Lead", "Referral", ContactStatus.ACTIVE, "Met at event", company, null));

        var page = contacts.search(organizationId, "anika", null, null,
            new PageableFactory().create(0, 10, "lastName", "asc", java.util.Set.of("lastName")));

        assertThat(page.getTotalElements()).isEqualTo(1);
        assertThat(page.getContent().get(0).getId()).isEqualTo(saved.getId());
        assertThat(page.getContent().get(0).getCompany().getName()).isEqualTo("Acme Systems");
        assertThat(contacts.search(UUID.randomUUID(), null, null, null,
            new PageableFactory().create(0, 10, "lastName", "asc", java.util.Set.of("lastName"))).getTotalElements()).isZero();
    }

    @Test
    void databaseRejectsCrossOrganizationCompanyAssociation() {
        UUID anotherOrganization = UUID.randomUUID();
        jdbc.update("insert into organizations (id, name, slug) values (?, ?, ?)", anotherOrganization, "Other workspace", "other-" + anotherOrganization);
        Company otherCompany = companies.save(new Company(UUID.randomUUID(), anotherOrganization, "Private Company", null, null,
            null, null, null, null, null, CompanyStatus.ACTIVE));

        assertThatThrownBy(() -> contacts.save(new Contact(UUID.randomUUID(), organizationId, "A", "Person", null,
            null, null, null, ContactStatus.ACTIVE, null, otherCompany, null)))
            .isInstanceOf(DataIntegrityViolationException.class);
    }
}
