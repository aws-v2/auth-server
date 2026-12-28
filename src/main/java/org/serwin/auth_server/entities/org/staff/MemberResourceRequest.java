package org.serwin.auth_server.entities.org.staff;


import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;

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

import java.math.BigDecimal;
import org.hibernate.annotations.UpdateTimestamp;
import org.serwin.auth_server.enums.org.staff.AllocationKey;
import org.serwin.auth_server.enums.org.staff.RequestStatus;
import org.serwin.auth_server.enums.org.staff.ResourceType;

import jakarta.persistence.Version;


@Entity
@Table(name = "member_resource_requests")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class MemberResourceRequest {
    @Id private UUID id;

    @Column(name = "organization_id", nullable = false, updatable = false)
    private UUID organizationId;

    @Column(name = "requested_by_member_id", nullable = false, updatable = false)
    private UUID requestedByMemberId;

    @Column(nullable = false, length = 160)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(name = "resource_type", nullable = false, length = 20)
    private ResourceType resourceType;

    @Column(columnDefinition = "TEXT")
    private String justification;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RequestStatus status;

    @Column(name = "decided_at")
    private Instant decidedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}