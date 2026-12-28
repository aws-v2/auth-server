package org.serwin.auth_server.entities.org.my_activity;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "activity_events")
public class ActivityEvent {
    @Id private String id;
    private String organizationId;
    private String userId;
    @Enumerated(EnumType.STRING) private ActivityCategory category;
    private String action;
    private String description;
    private Instant occurredAt;
    private String status;
    private String resourceName;
    private String resourceId;

    protected ActivityEvent() {}

    public ActivityEvent(String organizationId, String userId, ActivityCategory category, String action,
                         String description, String status, String resourceName, String resourceId) {
        this.id = UUID.randomUUID().toString();
        this.organizationId = organizationId;
        this.userId = userId;
        this.category = category;
        this.action = action;
        this.description = description;
        this.occurredAt = Instant.now();
        this.status = status;
        this.resourceName = resourceName;
        this.resourceId = resourceId;
    }

    public String getId() { return id; }
    public ActivityCategory getCategory() { return category; }
    public String getAction() { return action; }
    public String getDescription() { return description; }
    public Instant getOccurredAt() { return occurredAt; }
    public String getStatus() { return status; }
    public String getResourceName() { return resourceName; }
    public String getResourceId() { return resourceId; }
}
