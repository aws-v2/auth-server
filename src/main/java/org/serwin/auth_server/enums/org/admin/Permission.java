package org.serwin.auth_server.enums.org.admin;


import java.util.Arrays;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/**
 * PLACEHOLDER VALUES. Replace them with every id in config/permissions.ts.
 * The string passed to each constant must match the frontend id exactly.
 */
public enum Permission {
    EC2_VIEW("ec2:view"),
    EC2_MANAGE("ec2:manage"),
    S3_VIEW("s3:view"),
    S3_MANAGE("s3:manage"),
    BILLING_VIEW("billing:view"),
    BILLING_MANAGE("billing:manage");

    private final String id;

    Permission(String id) {
        this.id = id;
    }

    @JsonValue
    public String id() {
        return id;
    }

    @JsonCreator
    public static Permission fromId(String id) {
        return Arrays.stream(values())
                .filter(p -> p.id.equals(id))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown permission: " + id));
    }
}
