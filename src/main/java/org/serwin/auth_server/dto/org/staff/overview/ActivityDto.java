package org.serwin.auth_server.dto.org.staff.overview;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import org.serwin.auth_server.entities.org.staff.OrgActivity;


public record ActivityDto(UUID id, String title, String description, String resourceType, Instant createdAt, String status) {
    public static ActivityDto from(OrgActivity a) {
        return new ActivityDto(a.getId(), a.getTitle(),
                a.getDescription() == null ? "" : a.getDescription(),
                a.getResourceType() == null ? "General" : a.getResourceType().getLabel(),
                a.getCreatedAt(), a.getStatus().name().toLowerCase(Locale.ROOT));
    }
}