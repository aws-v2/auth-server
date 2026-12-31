package org.serwin.auth_server.entities.org.compute;

import java.util.Set;

public record MemberPermissions(boolean admin, Set<String> granted) {
    public boolean can(String permission) { return admin || granted.contains(permission); }
}
