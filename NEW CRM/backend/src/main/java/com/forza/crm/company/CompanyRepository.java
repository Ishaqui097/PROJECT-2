package com.forza.crm.company;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface CompanyRepository extends Repository<Company, UUID> {
    @Query("""
        select c from Company c
        where c.organizationId = :organizationId
          and (cast(:query as string) is null or lower(c.name) like concat('%', lower(cast(:query as string)), '%')
               or lower(coalesce(c.industry, '')) like concat('%', lower(cast(:query as string)), '%')
               or lower(coalesce(c.website, '')) like concat('%', lower(cast(:query as string)), '%'))
          and (:status is null or c.status = :status)
          and (cast(:industry as string) is null or lower(c.industry) = lower(cast(:industry as string)))
        """)
    Page<Company> search(@Param("organizationId") UUID organizationId, @Param("query") String query,
                         @Param("status") CompanyStatus status, @Param("industry") String industry, Pageable pageable);
    Optional<Company> findByIdAndOrganizationId(UUID id, UUID organizationId);
    Optional<Company> findFirstByOrganizationIdAndNameIgnoreCase(UUID organizationId, String name);
    boolean existsByOrganizationIdAndId(UUID organizationId, UUID id);
    Company save(Company company);
    void delete(Company company);
}
