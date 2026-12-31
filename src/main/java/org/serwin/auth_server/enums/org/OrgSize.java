package org.serwin.auth_server.enums.org;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum OrgSize {
    SIZE_1_10("1-10"),
    SIZE_11_50("11-50"),
    SIZE_51_200("51-200"),
    SIZE_201_1000("201-1000"),
    SIZE_1000_PLUS("1000+");

    private final String label;

    OrgSize(String label) { this.label = label; }

    /** The API speaks the form's language ("1-10"); the database stores the enum name. */
    @JsonValue
    public String getLabel() { return label; }

    @JsonCreator
    public static OrgSize fromLabel(String value) {
        for (OrgSize s : values()) {
            if (s.label.equals(value)) return s;
        }
        throw new IllegalArgumentException("Unknown organization size: " + value);
    }
}