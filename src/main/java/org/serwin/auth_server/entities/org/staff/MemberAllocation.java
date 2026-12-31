package org.serwin.auth_server.entities.org.staff;


import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.serwin.auth_server.enums.org.staff.AllocationKey;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;


@Entity
@Table(name = "member_allocations")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class MemberAllocation {
    @Id private UUID id;

    @Column(name = "organization_id", nullable = false, updatable = false)
    private UUID organizationId;

    @Column(name = "member_id", nullable = false, updatable = false)
    private UUID memberId;

    @Enumerated(EnumType.STRING)
    @Column(name = "resource_key", nullable = false, length = 30, updatable = false)
    private AllocationKey resourceKey;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal allocated;

    /** Maintained by the provisioning and metering pipeline, never computed on read */
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal used;

    @Version
    private Long version;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}