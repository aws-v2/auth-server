package org.serwin.auth_server.entities.org.resources_req;


import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "resource_requests")
public class ResourceRequest {
    @Id private String id;
    private String organizationId;
    private String requestedBy;
    private String title;
    @Enumerated(EnumType.STRING) private RequestType type;
    private String description;
    private String requestedCapacity;
    private String justification;
    @Enumerated(EnumType.STRING) private RequestStatus status;
    private Instant submittedAt;
    private String reviewNote;
    private Instant reviewedAt;
    private String reviewedBy;

    protected ResourceRequest() {}

    public ResourceRequest(String organizationId, String requestedBy, String title, RequestType type,
                           String description, String requestedCapacity, String justification) {
        this.id = "REQ-" + UUID.randomUUID();
        this.organizationId = organizationId;
        this.requestedBy = requestedBy;
        this.title = title;
        this.type = type;
        this.description = description;
        this.requestedCapacity = requestedCapacity;
        this.justification = justification;
        this.status = RequestStatus.PENDING;
        this.submittedAt = Instant.now();
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public RequestType getType() { return type; }
    public String getDescription() { return description; }
    public String getRequestedCapacity() { return requestedCapacity; }
    public String getJustification() { return justification; }
    public RequestStatus getStatus() { return status; }
    public Instant getSubmittedAt() { return submittedAt; }
    public String getReviewNote() { return reviewNote; }
    public Instant getReviewedAt() { return reviewedAt; }
    public String getReviewedBy() { return reviewedBy; }
}
