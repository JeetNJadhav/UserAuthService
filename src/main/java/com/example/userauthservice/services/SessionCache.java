package com.example.userauthservice.services;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

@Component
public class SessionCache {
    private static final Logger log = LoggerFactory.getLogger(SessionCache.class);
    private final StringRedisTemplate redis;
    private final ObjectMapper json;
    private final String prefix;
    private final Duration ttl;

    public SessionCache(StringRedisTemplate redis, ObjectMapper json,
                        @Value("${auth.cache.namespace}") String namespace,
                        @Value("${auth.cache.ttl}") Duration ttl) {
        if (ttl.toMillis() < 1 || ttl.compareTo(Duration.ofMinutes(5)) > 0) {
            throw new IllegalArgumentException("AUTH_CACHE_TTL must be between 1ms and 5m");
        }
        this.redis = redis;
        this.json = json;
        this.prefix = namespace + ":";
        this.ttl = ttl;
    }

    private record Entry(String userVersion, String roleVersion, long validUntil, SessionIdentity identity) {}

    // One MGET per hit. Versions are captured BEFORE MySQL so a delayed load
    // cannot restore an entry following a concurrent revocation.
    public SessionIdentity load(UUID subject, String digest, Function<String, SessionIdentity> lookup) {
        String key = prefix + "token:" + digest;
        String userKey = prefix + "user:" + subject;
        String roleKey = prefix + "roles";
        String userVersion;
        String roleVersion;
        long deadline = System.currentTimeMillis() + ttl.toMillis();
        try {
            List<String> values = redis.opsForValue().multiGet(List.of(key, userKey, roleKey));
            if (values == null) values = java.util.Collections.nCopies(3, null);
            userVersion = values.get(1);
            roleVersion = values.get(2);
            if (values.get(0) != null && userVersion != null && roleVersion != null) {
                Entry entry = json.readValue(values.get(0), Entry.class);
                if (entry != null && entry.validUntil() > System.currentTimeMillis()
                        && userVersion.equals(entry.userVersion())
                        && roleVersion.equals(entry.roleVersion()) && valid(subject, entry.identity())) {
                    return entry.identity();
                }
            }
            if (userVersion == null) userVersion = initialize(userKey);
            if (roleVersion == null) roleVersion = initialize(roleKey);
        } catch (DataAccessException | JsonProcessingException ex) {
            log.warn("Identity cache read failed ({}), using MySQL", ex.getClass().getSimpleName());
            return lookup.apply(digest);
        }

        SessionIdentity identity = lookup.apply(digest);
        if (!valid(subject, identity)) return null;
        long remaining = Math.min(deadline, identity.expiry()) - System.currentTimeMillis();
        if (remaining > 0 && userVersion != null && roleVersion != null) {
            try {
                String value = json.writeValueAsString(new Entry(userVersion, roleVersion, deadline, identity));
                redis.opsForValue().set(key, value, Duration.ofMillis(remaining));
            } catch (DataAccessException | JsonProcessingException ex) {
                log.warn("Identity cache write failed ({})", ex.getClass().getSimpleName());
            }
        }
        return identity;
    }

    private boolean valid(UUID subject, SessionIdentity identity) {
        return identity != null && subject.equals(identity.userId()) && identity.roles() != null
                && identity.expiry() > System.currentTimeMillis();
    }

    private String initialize(String key) {
        String version = UUID.randomUUID().toString();
        return Boolean.TRUE.equals(redis.opsForValue().setIfAbsent(key, version, ttl.multipliedBy(10)))
                ? version : redis.opsForValue().get(key);
    }

    public void invalidateUser(UUID userId) {
        invalidateAfterCommit(prefix + "user:" + userId);
    }

    public void invalidateRoles() {
        invalidateAfterCommit(prefix + "roles");
    }

    private void invalidateAfterCommit(String key) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            evict(key);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                evict(key);
            }
        });
    }

    private void evict(String key) {
        try {
            redis.delete(key);
        } catch (DataAccessException ex) {
            log.error("Redis invalidation failed ({}), cached identities expire within {}",
                    ex.getClass().getSimpleName(), ttl);
        }
    }
}
