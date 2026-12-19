package com.example.userauthservice.services;

import org.springframework.stereotype.Component;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

// Phase 2 always reads the database. Phase 3 fills in this class.
@Component
public class SessionCache {
    public record Identity(UUID userId, Set<String> roles, long expiry) {}

    public Identity load(String digest, Function<String, Identity> lookup) {
        return lookup.apply(digest);
    }

    public void revoke(String digest) {
        // No locally cached entry yet. Logout already updated the database.
    }
}
