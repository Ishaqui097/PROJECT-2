package com.forza.crm.organization;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrganizationMembershipRepository extends JpaRepository<OrganizationMembership, UUID> {
    @Query(value = "select m.role from organization_memberships m join app_users u on u.id = m.user_id join organizations o on o.id = m.organization_id where m.organization_id = :organizationId and u.identity_subject = :subject and m.status = 'ACTIVE' and u.status = 'ACTIVE' and o.status = 'ACTIVE'", nativeQuery = true)
    Optional<String> findActiveRole(@Param("organizationId") UUID organizationId, @Param("subject") String subject);

    @Query(value = "select exists(select 1 from organization_memberships m join app_users u on u.id = m.user_id join organizations o on o.id = m.organization_id where m.organization_id = :organizationId and u.identity_subject = :subject and m.status = 'ACTIVE' and u.status = 'ACTIVE' and o.status = 'ACTIVE')", nativeQuery = true)
    boolean existsActiveMembership(@Param("organizationId") UUID organizationId, @Param("subject") String subject);

    @Query("select m from OrganizationMembership m where m.userId = :userId and m.status = 'ACTIVE' order by m.createdAt asc")
    List<OrganizationMembership> findActiveByUserId(@Param("userId") UUID userId);

    boolean existsByUserIdAndStatus(UUID userId, String status);
}
