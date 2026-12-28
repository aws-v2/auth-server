package org.serwin.auth_server.dto.org.staff.overview;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

import org.serwin.auth_server.entities.org.staff.MemberResourceRequest;


public record RequestDto(UUID id, String title, String resourceType, Instant requestedAt, String status) {
    public static RequestDto from(MemberResourceRequest r) {
        return new RequestDto(r.getId(), r.getTitle(), r.getResourceType().getLabel(),
                r.getCreatedAt(), r.getStatus().name().toLowerCase(Locale.ROOT));
    }
}
