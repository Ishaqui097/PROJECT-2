package com.forza.crm.organization;

import java.util.UUID;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "organization_memberships")
public class OrganizationMembership {
    @Id private UUID id;
    protected OrganizationMembership() {}
}
