package org.serwin.auth_server.dto.org.staff.overview;

import java.math.BigDecimal;

import org.serwin.auth_server.entities.org.staff.MemberAllocation;
import org.serwin.auth_server.enums.org.staff.AllocationKey;


public record AllocationDto(String key, String label, String unit, BigDecimal allocated, BigDecimal used) {
    public static AllocationDto from(MemberAllocation a) {
        AllocationKey k = a.getResourceKey();
        return new AllocationDto(k.getKey(), k.getLabel(), k.getUnit(), a.getAllocated(), a.getUsed());
    }
}

