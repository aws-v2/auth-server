package org.serwin.auth_server.dto.org.staff.my_activity;
import java.time.Instant;

import org.serwin.auth_server.entities.org.my_activity.ActivityCategory;
import org.serwin.auth_server.entities.org.my_activity.ActivityEvent;

public record ActivityDto(
        String id, ActivityCategory category, String action, String description,
        Instant occurredAt, String status, String resourceName, String resourceId) {

    public static ActivityDto from(ActivityEvent e) {
        return new ActivityDto(e.getId(), e.getCategory(), e.getAction(), e.getDescription(),
                e.getOccurredAt(), e.getStatus(), e.getResourceName(), e.getResourceId());
    }
}
