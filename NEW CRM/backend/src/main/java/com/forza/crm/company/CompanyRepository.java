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
          and (:query is null or lower(c.name) like concat('%', lower(:query), '%')
               or lower(coalesce(c.industry, '')) like concat('%', lower(:query), '%')
               or lower(coalesce(c.website, '')) like concat('%', lower(:query), '%'))
          and (:status is null or c.status = :status)
          and (:industry is null or lower(c.industry) = lower(:industry))
        """)
    Page<Company> search(@Param("organizationId") UUID organizationId, @Param("query") String query,
                         @Param("status") CompanyStatus status, @Param("industry") String industry, Pageable pageable);
    Optional<Company> findByIdAndOrganizationId(UUID id, UUID organizationId);
    boolean existsByOrganizationIdAndId(UUID organizationId, UUID id);
    Company save(Company company);
    void delete(Company company);
}
