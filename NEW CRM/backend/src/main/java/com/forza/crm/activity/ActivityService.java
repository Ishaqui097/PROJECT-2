package com.forza.crm.activity;

import java.util.Set;
import java.util.UUID;
import com.forza.crm.common.PageResponse;
import com.forza.crm.common.PageableFactory;
import com.forza.crm.organization.OrganizationMembershipRepository;
import com.forza.crm.security.TenantAccessService;
import com.forza.crm.security.TenantContext;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class ActivityService {
    private static final Set<String> SORT_FIELDS = Set.of("subject", "type", "status", "priority", "dueAt", "createdAt", "updatedAt");

    private final ActivityRepository activities;
    private final OrganizationMembershipRepository memberships;
    private final PageableFactory pageableFactory;
    private final TenantAccessService tenantAccess;

    public ActivityService(
        ActivityRepository activities,
        OrganizationMembershipRepository memberships,
        PageableFactory pageableFactory,
        TenantAccessService tenantAccess
    ) {
        this.activities = activities;
        this.memberships = memberships;
        this.pageableFactory = pageableFactory;
        this.tenantAccess = tenantAccess;
    }

    public PageResponse<ActivityResponse> list(
        TenantContext tenant,
        String q,
        ActivityType type,
        ActivityStatus status,
        ActivityPriority priority,
        int page,
        int size,
        String sort,
        String direction
    ) {
        Page<Activity> result = activities.search(
            tenant.organizationId(),
            clean(q),
            type,
            status,
            priority,
            pageableFactory.create(page, size, sort, direction, SORT_FIELDS)
        );
        return PageResponse.from(result.map(ActivityResponse::from));
    }

    public ActivityResponse get(TenantContext tenant, UUID id) {
        return ActivityResponse.from(requireActivity(tenant, id));
    }

    @Transactional
    public ActivityResponse create(TenantContext tenant, ActivityRequest request) {
        tenantAccess.requireWrite(tenant);
        String owner = clean(request.ownerSubject());
        if (owner == null) owner = tenant.subject();
        requireOwner(tenant, owner);

        Activity activity = new Activity(
            UUID.randomUUID(),
            tenant.organizationId(),
            request.type(),
            request.subject().trim(),
            clean(request.description()),
            request.status(),
            request.priority(),
            request.dueAt(),
            owner,
            request.contactId(),
            request.companyId(),
            request.leadId(),
            request.dealId()
        );
        return ActivityResponse.from(activities.save(activity));
    }

    @Transactional
    public ActivityResponse update(TenantContext tenant, UUID id, ActivityRequest request) {
        tenantAccess.requireWrite(tenant);
        Activity activity = requireActivity(tenant, id);
        String owner = clean(request.ownerSubject());
        if (owner == null) owner = activity.getOwnerSubject() != null ? activity.getOwnerSubject() : tenant.subject();
        requireOwner(tenant, owner);

        activity.update(
            request.type(),
            request.subject().trim(),
            clean(request.description()),
            request.status(),
            request.priority(),
            request.dueAt(),
            owner,
            request.contactId(),
            request.companyId(),
            request.leadId(),
            request.dealId()
        );
        return ActivityResponse.from(activities.save(activity));
    }

    @Transactional
    public ActivityResponse complete(TenantContext tenant, UUID id) {
        tenantAccess.requireWrite(tenant);
        Activity activity = requireActivity(tenant, id);
        activity.markCompleted();
        return ActivityResponse.from(activities.save(activity));
    }

    @Transactional
    public void delete(TenantContext tenant, UUID id) {
        tenantAccess.requireManager(tenant);
        activities.delete(requireActivity(tenant, id));
    }

    private Activity requireActivity(TenantContext tenant, UUID id) {
        return activities.findByIdAndOrganizationId(id, tenant.organizationId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Activity not found."));
    }

    private void requireOwner(TenantContext tenant, String subject) {
        if (subject != null && !subject.isBlank() && !memberships.existsActiveMembership(tenant.organizationId(), subject.trim())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Activity owner must be an active member of this organization.");
        }
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
