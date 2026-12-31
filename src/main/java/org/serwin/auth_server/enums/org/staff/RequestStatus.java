package org.serwin.auth_server.enums.org.staff;

public enum RequestStatus {  APPROVED, REJECTED, PROVISIONING, CANCELLED ,   PENDING, UNDER_REVIEW, ;

    public static RequestStatus from(String status) {
        return switch (status.toUpperCase()) {
            case "PENDING" -> PENDING;
            case "UNDER_REVIEW" -> UNDER_REVIEW;
            case "APPROVED" -> APPROVED;
            case "REJECTED" -> REJECTED;
            case "CANCELLED" -> CANCELLED;
            default -> throw new IllegalArgumentException("Unknown status: " + status);
        };
    }
}


 