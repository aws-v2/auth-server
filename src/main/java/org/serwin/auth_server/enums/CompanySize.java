package org.serwin.auth_server.enums;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
public enum CompanySize {

    SIZE_1_10("1-10"),
    SIZE_11_50("11-50"),
    SIZE_51_200("51-200"),
    SIZE_201_1000("201-1000"),
    SIZE_1000_PLUS("1000+");

    private final String label;

    CompanySize(String label) {
        this.label = label;
    }

    @JsonValue
    public String getLabel() {
        return label;
    }

    @JsonCreator
    public static CompanySize fromLabel(String value) {
        for (CompanySize size : values()) {
            if (size.label.equals(value)) {
                return size;
            }
        }

        throw new IllegalArgumentException(
            "Unknown company size: " + value
        );
    }
}