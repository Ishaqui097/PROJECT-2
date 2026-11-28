package com.forza.crm.contact;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface ContactRepository extends Repository<Contact, UUID> {
    @Query("""
        select c from Contact c left join c.company co
        where c.organizationId = :organizationId
          and (cast(:query as string) is null or lower(concat(concat(c.firstName, ' '), c.lastName)) like concat('%', lower(cast(:query as string)), '%')
               or lower(coalesce(c.email, '')) like concat('%', lower(cast(:query as string)), '%')
               or lower(coalesce(c.phone, '')) like concat('%', lower(cast(:query as string)), '%')
               or lower(coalesce(c.jobTitle, '')) like concat('%', lower(cast(:query as string)), '%')
               or lower(coalesce(co.name, '')) like concat('%', lower(cast(:query as string)), '%'))
          and (:status is null or c.status = :status)
          and (:companyId is null or co.id = :companyId)
        """)
    @EntityGraph(attributePaths = "company")
    Page<Contact> search(@Param("organizationId") UUID organizationId, @Param("query") String query,
                         @Param("status") ContactStatus status, @Param("companyId") UUID companyId, Pageable pageable);
    Optional<Contact> findByIdAndOrganizationId(UUID id, UUID organizationId);
    Optional<Contact> findFirstByOrganizationIdAndEmailIgnoreCase(UUID organizationId, String email);
    boolean existsByOrganizationIdAndCompany_Id(UUID organizationId, UUID companyId);
    long countByOrganizationIdAndCompany_Id(UUID organizationId, UUID companyId);
    boolean existsByOrganizationIdAndEmailIgnoreCase(UUID organizationId, String email);
    boolean existsByOrganizationIdAndEmailIgnoreCaseAndIdNot(UUID organizationId, String email, UUID id);
    Contact save(Contact contact);
    void delete(Contact contact);
}
