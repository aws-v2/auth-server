package org.serwin.auth_server.entities.org.aiml;

import com.fasterxml.jackson.annotation.JsonValue;

public enum WorkloadStatus {
    RUNNING, COMPLETED, QUEUED, FAILED, STOPPED;

    @JsonValue
    public String json() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }
}
