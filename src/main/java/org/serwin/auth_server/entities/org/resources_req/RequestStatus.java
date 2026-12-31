package org.serwin.auth_server.entities.org.resources_req;
import com.fasterxml.jackson.annotation.JsonValue;

public enum RequestStatus {
    PENDING, UNDER_REVIEW, APPROVED, REJECTED, CANCELLED;

    @JsonValue
    public String json() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }
}
