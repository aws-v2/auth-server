package org.serwin.auth_server.util.org;


import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import lombok.RequiredArgsConstructor;

import org.serwin.auth_server.entities.User;
import org.serwin.auth_server.repository.UserRepository;

@Component
@RequiredArgsConstructor
public class CurrentUserResolver {

    private final UserRepository userRepository;

    public UUID id(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated");
        }

        String name = authentication.getName();

        // If the token subject is already the user id, use it directly
        try {
            return UUID.fromString(name);
        } catch (IllegalArgumentException ignored) {
            // it's an email: fall through to the lookup
        }

        return userRepository.findByEmail(name)          // use your repository's real method name
                .map(User::getId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unknown user"));
    }
}