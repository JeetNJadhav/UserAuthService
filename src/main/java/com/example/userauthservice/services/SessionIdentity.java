package com.example.userauthservice.services;

import java.util.Set;
import java.util.UUID;

public record SessionIdentity(
        UUID userId,
        Set<String> roles,
        long expiry
) {}