package org.serwin.auth_server.util.org;

 
import java.util.UUID;

import org.springframework.security.core.Authentication;

public final class SecurityUtils {
    private SecurityUtils() {}

    /** Adjust if your principal is not the user's UUID. */
    public static UUID currentUserId(Authentication authentication) {
        return UUID.fromString(authentication.getName());
    }
}