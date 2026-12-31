package org.serwin.auth_server.entities.org.aiml;


import com.fasterxml.jackson.annotation.JsonValue;

public enum WorkloadType {
    TRAINING, INFERENCE, NOTEBOOK;

    @JsonValue
    public String json() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }
}
