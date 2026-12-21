package com.example.userauthservice.services;

import com.example.userauthservice.configs.SessionProperties;
import com.example.userauthservice.exceptions.InvalidResetTokenException;
import com.example.userauthservice.models.*;
import com.example.userauthservice.repos.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Opt in only with a disposable schema and Redis instance. No external email or OAuth calls.
@EnabledIfEnvironmentVariable(named = "AUTH_REDIS_IT", matches = "true")
@SpringBootTest(properties = {
        "spring.datasource.url=${AUTH_TEST_DB_URL}",
        "spring.datasource.username=${AUTH_TEST_DB_USER}",
        "spring.datasource.password=${AUTH_TEST_DB_PASSWORD}",
        "auth.cache.namespace=auth-it:identity",
        "spring.session.redis.namespace=auth-it:http",
        "spring.jpa.show-sql=false"
})
@AutoConfigureMockMvc
class RedisAuthIntegrationTest {
    @Autowired UserSessionRepo sessionRows;
    @Autowired SessionProperties properties;
    @Autowired UserRepo users;
    @Autowired RoleRepo roles;
    @Autowired PasswordResetTokenRepo tokens;
    @Autowired PasswordResetService resets;
    @Autowired SessionCache cache;
    @Autowired ISessionService sessions;
    @Autowired IJwtService jwt;
    @Autowired TransactionTemplate tx;
    @Autowired StringRedisTemplate redis;
    @Autowired ObjectMapper mapper;
    @Autowired MockMvc mvc;

    private User account() {
        User user = new User();
        user.setEmailId(UUID.randomUUID() + "@example.com");
        user.setPassword("unused");
        return users.save(user);
    }

    @Test
    void cacheHitAcrossInstancesAndSelectiveLogout() {
        User user = account();
        String first = sessions.createSession(user);
        String second = sessions.createSession(user);
        SessionIdentity expected = sessions.identity(first).orElseThrow();
        assertTrue(sessions.identity(second).isPresent());
        SessionCache replica = new SessionCache(redis, mapper, "auth-it:identity", Duration.ofSeconds(30));
        String digest = jwt.digest(first);
        assertEquals(expected, replica.load(user.getId(), digest, ignored -> fail("Unexpected DB read")));
        String key = "auth-it:identity:token:" + digest;
        assertFalse(redis.opsForValue().get(key).contains(first));
        assertTrue(redis.getExpire(key) > 0 && redis.getExpire(key) <= 30);
        sessions.logout(first);
        assertTrue(sessions.identity(first).isEmpty());
        assertTrue(sessions.identity(second).isPresent());
    }

    @Test
    void roleMembershipRoleStatusAndAccountChangesInvalidateWarmEntries() {
        User user = account();
        String token = sessions.createSession(user);
        assertTrue(sessions.identity(token).orElseThrow().roles().isEmpty());
        Role role = new Role();
        role.setValue("ROLE_TEST_" + UUID.randomUUID());
        roles.save(role);
        tx.executeWithoutResult(s -> users.findById(user.getId()).orElseThrow().getRoleList().add(role));
        assertTrue(sessions.identity(token).orElseThrow().roles().contains(role.getValue()));
        role.setStatus(Status.INACTIVE);
        roles.save(role);
        assertTrue(sessions.identity(token).orElseThrow().roles().isEmpty());
        tx.executeWithoutResult(s -> users.findById(user.getId()).orElseThrow().setStatus(Status.INACTIVE));
        assertTrue(sessions.identity(token).isEmpty());
    }

    @Test
    void rollbackRetainsSessionAndDelayedFillCannotRestoreRevokedAccess() {
        User user = account();
        String token = sessions.createSession(user);
        tx.executeWithoutResult(s -> {
            sessions.logout(token);
            s.setRollbackOnly();
        });
        SessionIdentity stale = sessions.identity(token).orElseThrow();
        cache.invalidateUser(user.getId());
        cache.load(user.getId(), jwt.digest(token), ignored -> {
            sessions.logout(token);
            return stale;
        });
        assertTrue(sessions.identity(token).isEmpty());
    }

    @Test
    void concurrentPasswordResetAcceptsOnlyOneRequestAndRevokesBothSessions() throws Exception {
        User user = account();
        String first = sessions.createSession(user);
        String second = sessions.createSession(user);
        assertTrue(sessions.identity(first).isPresent());
        assertTrue(sessions.identity(second).isPresent());
        String secret = UUID.randomUUID().toString();
        PasswordResetToken link = new PasswordResetToken();
        link.setUser(user);
        link.setTokenHash(jwt.digest(secret));
        link.setExpiry(System.currentTimeMillis() + 60000);
        tokens.save(link);
        CyclicBarrier start = new CyclicBarrier(2);
        Callable<Boolean> attempt = () -> {
            start.await(5, TimeUnit.SECONDS);
            try {
                resets.resetPassword(secret, UUID.randomUUID().toString());
                return true;
            } catch (InvalidResetTokenException expected) {
                return false;
            }
        };
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> a = pool.submit(attempt);
            Future<Boolean> b = pool.submit(attempt);
            assertNotEquals(a.get(15, TimeUnit.SECONDS), b.get(15, TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
        }
        assertTrue(sessions.identity(first).isEmpty());
        assertTrue(sessions.identity(second).isEmpty());
    }

    @Test
    void cacheLifetimeCannotExceedSessionAndInvalidResultsAreNotStored() {
        UUID id = UUID.randomUUID();
        String digest = jwt.digest(UUID.randomUUID().toString());
        String key = "auth-it:identity:token:" + digest;
        assertNull(cache.load(id, digest, ignored -> null));
        assertNull(cache.load(id, digest, ignored -> new SessionIdentity(id, Set.of(), 1L)));
        assertNull(cache.load(id, digest, ignored -> new SessionIdentity(UUID.randomUUID(), Set.of(), Long.MAX_VALUE)));
        assertFalse(redis.hasKey(key));
        SessionIdentity shortSession = new SessionIdentity(id, Set.of(), System.currentTimeMillis() + 5000);
        cache.load(id, digest, ignored -> shortSession);
        long remaining = redis.getExpire(key, TimeUnit.MILLISECONDS);
        assertTrue(remaining > 0 && remaining <= 5000);
    }

    @Test
    void unavailableIdentityCacheFallsBackToMySqlAndStillRejectsLoggedOutTokens() {
        // A separate, unreachable local endpoint leaves the shared test Redis running.
        LettuceConnectionFactory offline = new LettuceConnectionFactory("127.0.0.1", 1);
        offline.afterPropertiesSet();
        try {
            SessionCache unavailable = new SessionCache(new StringRedisTemplate(offline), mapper,
                    "offline", Duration.ofSeconds(30));
            SessionService fallback = new SessionService(sessionRows, jwt, properties, unavailable);
            User user = account();
            String token = sessions.createSession(user);
            assertEquals(user.getId(), fallback.identity(token).orElseThrow().userId());
            sessions.logout(token);
            assertTrue(fallback.identity(token).isEmpty());
        } finally {
            offline.destroy();
        }
    }

    @Test
    void csrfAndOAuthStateUseRedis() throws Exception {
        var response = mvc.perform(get("/auth/csrf")).andExpect(status().isOk()).andReturn().getResponse();
        assertTrue(response.getHeader("Set-Cookie").startsWith("AUTH_FLOW="));
        Set<String> before = redis.keys("auth-it:http:sessions:*");
        assertFalse(before.isEmpty());
        mvc.perform(get("/oauth2/authorization/google")).andExpect(status().is3xxRedirection());
        assertTrue(redis.keys("auth-it:http:sessions:*").size() > before.size());
    }
}
