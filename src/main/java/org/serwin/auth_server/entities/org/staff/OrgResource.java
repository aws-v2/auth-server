package org.serwin.auth_server.entities.org.staff;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.serwin.auth_server.enums.org.staff.ResourceStatus;
import org.serwin.auth_server.enums.org.staff.ResourceType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;


@Entity
@Table(name = "org_resources")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class OrgResource {
    @Id private UUID id;

    @Column(name = "organization_id", nullable = false, updatable = false)
    private UUID organizationId;

    @Enumerated(EnumType.STRING)
    @Column(name = "resource_type", nullable = false, length = 20, updatable = false)
    private ResourceType resourceType;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(name = "external_id", length = 100)
    private String externalId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ResourceStatus status;

    @Column(name = "created_by_member_id")
    private UUID createdByMemberId;

    @Column(name = "assigned_to_member_id")
    private UUID assignedToMemberId;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}