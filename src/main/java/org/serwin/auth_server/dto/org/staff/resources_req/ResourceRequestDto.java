package org.serwin.auth_server.dto.org.staff.resources_req;


import java.time.Instant;

import org.serwin.auth_server.entities.org.resources_req.RequestStatus;
import org.serwin.auth_server.entities.org.resources_req.RequestType;
import org.serwin.auth_server.entities.org.resources_req.ResourceRequest;

public record ResourceRequestDto(
        String id, String title, RequestType type, String description, String requestedCapacity,
        String justification, RequestStatus status, Instant submittedAt,
        String reviewNote, Instant reviewedAt, String reviewedBy) {
            
    public static ResourceRequestDto from(ResourceRequest r) {
        return new ResourceRequestDto(r.getId(), r.getTitle(), r.getType(), r.getDescription(),
                r.getRequestedCapacity(), r.getJustification(), r.getStatus(), r.getSubmittedAt(),
                r.getReviewNote(), r.getReviewedAt(), r.getReviewedBy());
    }
}
