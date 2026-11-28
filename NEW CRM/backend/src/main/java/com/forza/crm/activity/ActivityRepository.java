package com.forza.crm.activity;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface ActivityRepository extends Repository<Activity, UUID> {
    @Query("""
        select a from Activity a
        where a.organizationId = :organizationId
          and (cast(:query as string) is null
               or lower(a.subject) like concat('%', lower(cast(:query as string)), '%')
               or lower(coalesce(a.description, '')) like concat('%', lower(cast(:query as string)), '%'))
          and (:type is null or a.type = :type)
          and (:status is null or a.status = :status)
          and (:priority is null or a.priority = :priority)
        """)
    Page<Activity> search(
        @Param("organizationId") UUID organizationId,
        @Param("query") String query,
        @Param("type") ActivityType type,
        @Param("status") ActivityStatus status,
        @Param("priority") ActivityPriority priority,
        Pageable pageable
    );

    Optional<Activity> findByIdAndOrganizationId(UUID id, UUID organizationId);
    List<Activity> findTop10ByOrganizationIdAndStatusInAndDueAtBeforeOrderByDueAtAsc(
        UUID organizationId, List<ActivityStatus> statuses, Instant now
    );
    long countByOrganizationIdAndStatusInAndDueAtBefore(UUID organizationId, List<ActivityStatus> statuses, Instant now);
    long countByOrganizationIdAndStatusIn(UUID organizationId, List<ActivityStatus> statuses);
    Activity save(Activity activity);
    void delete(Activity activity);
}
