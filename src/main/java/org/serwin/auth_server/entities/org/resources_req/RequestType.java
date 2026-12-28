package org.serwin.auth_server.entities.org.resources_req;


import com.fasterxml.jackson.annotation.JsonValue;

public enum RequestType {
    COMPUTE, DATABASE, STORAGE, AI_ML, OTHER;

    @JsonValue
    public String json() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }
}
