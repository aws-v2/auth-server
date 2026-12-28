package org.serwin.auth_server.entities.org.my_activity;
import com.fasterxml.jackson.annotation.JsonValue;

public enum ActivityCategory {
    RESOURCE, REQUEST, ACCESS, ACCOUNT, BILLING;

    @JsonValue
    public String json() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }
}
