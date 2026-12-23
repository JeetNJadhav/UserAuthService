package com.example.userauthservice.events;

import java.time.Instant;
import java.util.UUID;

public record UserEvent(UUID eventId, Type eventType, UUID userId, String occurredAt, String emailId) {
    public enum Type { USER_REGISTERED }

    public static UserEvent registered(UUID id, String email) {
        return new UserEvent(UUID.randomUUID(), Type.USER_REGISTERED, id, Instant.now().toString(), email);
    }

    @Override
    public String toString() {
        return "UserEvent[" + eventType + ", " + eventId + "]";
    }
}
