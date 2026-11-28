package com.forza.crm.deal;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface DealRepository extends Repository<Deal, UUID> {
    @Query("""
        select d from Deal d left join d.company co left join d.contact c
        where d.organizationId = :organizationId
          and (cast(:query as string) is null
               or lower(d.title) like concat('%', lower(cast(:query as string)), '%')
               or lower(coalesce(co.name, '')) like concat('%', lower(cast(:query as string)), '%')
               or lower(coalesce(c.firstName, '')) like concat('%', lower(cast(:query as string)), '%')
               or lower(coalesce(c.lastName, '')) like concat('%', lower(cast(:query as string)), '%'))
          and (:stage is null or d.stage = :stage)
          and (cast(:pipelineName as string) is null or lower(d.pipelineName) = lower(cast(:pipelineName as string)))
        """)
    @EntityGraph(attributePaths = {"company", "contact"})
    Page<Deal> search(
        @Param("organizationId") UUID organizationId,
        @Param("query") String query,
        @Param("stage") DealStage stage,
        @Param("pipelineName") String pipelineName,
        Pageable pageable
    );

    @EntityGraph(attributePaths = {"company", "contact"})
    Optional<Deal> findByIdAndOrganizationId(UUID id, UUID organizationId);

    @EntityGraph(attributePaths = {"company", "contact"})
    List<Deal> findByOrganizationIdOrderByUpdatedAtDesc(UUID organizationId);

    Deal save(Deal deal);
    void delete(Deal deal);
}
