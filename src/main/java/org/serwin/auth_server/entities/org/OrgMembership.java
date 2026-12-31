package org.serwin.auth_server.entities.org;


import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import org.serwin.auth_server.enums.MembershipRole;
import org.serwin.auth_server.enums.MembershipStatus;
import org.serwin.auth_server.enums.org.admin.Permission;

import jakarta.persistence.*;

@Entity
@Table(
    name = "org_memberships",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_org_membership_org_user",
        columnNames = {"organization_id", "user_id"}),
    indexes = @Index(name = "idx_org_membership_user", columnList = "user_id")
)
public class OrgMembership {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "organization_id", nullable = false, updatable = false)
    private UUID organizationId;

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private MembershipRole role;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }
@Enumerated(EnumType.STRING)
@Column(nullable = false, length = 16)
private MembershipStatus status = MembershipStatus.ACTIVE;

@ElementCollection
@CollectionTable(name = "org_member_permissions",
        joinColumns = @JoinColumn(name = "membership_id"))
@Enumerated(EnumType.STRING)
@Column(name = "permission", nullable = false, length = 64)
private Set<Permission> permissions = new HashSet<>();

public MembershipStatus getStatus() { return status; }
public void setStatus(MembershipStatus status) { this.status = status; }

public Set<Permission> getPermissions() { return permissions; }
    public UUID getId() { return id; }

    public UUID getOrganizationId() { return organizationId; }
    public void setOrganizationId(UUID organizationId) { this.organizationId = organizationId; }

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }

    public MembershipRole getRole() { return role; }
    public void setRole(MembershipRole role) { this.role = role; }

    public Instant getCreatedAt() { return createdAt; }

}