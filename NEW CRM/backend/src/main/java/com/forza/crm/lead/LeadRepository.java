package com.forza.crm.lead;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface LeadRepository extends Repository<Lead, UUID> {
    @Query("""
        select l from Lead l left join l.company co
        where l.organizationId = :organizationId
          and (cast(:query as string) is null
               or lower(concat(concat(l.firstName, ' '), l.lastName)) like concat('%', lower(cast(:query as string)), '%')
               or lower(coalesce(l.email, '')) like concat('%', lower(cast(:query as string)), '%')
               or lower(coalesce(l.phone, '')) like concat('%', lower(cast(:query as string)), '%')
               or lower(coalesce(l.jobTitle, '')) like concat('%', lower(cast(:query as string)), '%')
               or lower(coalesce(l.companyName, '')) like concat('%', lower(cast(:query as string)), '%')
               or lower(coalesce(co.name, '')) like concat('%', lower(cast(:query as string)), '%'))
          and (:status is null or l.status = :status)
          and (:priority is null or l.priority = :priority)
          and (cast(:source as string) is null or lower(coalesce(l.source, '')) = lower(cast(:source as string)))
        """)
    @EntityGraph(attributePaths = "company")
    Page<Lead> search(
        @Param("organizationId") UUID organizationId,
        @Param("query") String query,
        @Param("status") LeadStatus status,
        @Param("priority") LeadPriority priority,
        @Param("source") String source,
        Pageable pageable
    );

    @EntityGraph(attributePaths = "company")
    Optional<Lead> findByIdAndOrganizationId(UUID id, UUID organizationId);
    Optional<Lead> findFirstByOrganizationIdAndEmailIgnoreCase(UUID organizationId, String email);
    boolean existsByOrganizationIdAndEmailIgnoreCase(UUID organizationId, String email);
    boolean existsByOrganizationIdAndEmailIgnoreCaseAndIdNot(UUID organizationId, String email, UUID id);
    Lead save(Lead lead);
    void delete(Lead lead);
}
