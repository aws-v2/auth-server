
package org.serwin.auth_server.repository.org;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.serwin.auth_server.entities.org.staff.MemberAllocation;
import org.serwin.auth_server.enums.org.staff.AllocationKey;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;


public interface MemberAllocationRepository extends JpaRepository<MemberAllocation, UUID> {

    // Dashboard: only allocations the member actually has
    List<MemberAllocation> findByOrganizationIdAndMemberIdAndAllocatedGreaterThan(
            UUID organizationId, UUID memberId, BigDecimal min);

    // My compute: the member's cpu_hours / gpu_hours / active_vms rows
    List<MemberAllocation> findByOrganizationIdAndMemberIdAndResourceKeyIn(
            UUID organizationId, UUID memberId, Collection<AllocationKey> keys);
}




