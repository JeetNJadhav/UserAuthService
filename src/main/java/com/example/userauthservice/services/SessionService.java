package com.example.userauthservice.services;

import com.example.userauthservice.configs.SessionProperties;
import com.example.userauthservice.models.Role;
import com.example.userauthservice.models.Status;
import com.example.userauthservice.models.User;
import com.example.userauthservice.models.UserSession;
import com.example.userauthservice.repos.UserSessionRepo;
import io.jsonwebtoken.Claims;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SessionService implements ISessionService{

    private final UserSessionRepo userSessionRepo;
    private final IJwtService jwtService;
    private final SessionProperties sessionProperties;
    private final SessionCache cache;

    @Override
    @Transactional
    public String createSession(User user) {

        long expiryTime = System.currentTimeMillis()
                + sessionProperties.getSessionDurationMs();

        String token = jwtService.generateToken(user, expiryTime);

        UserSession session = new UserSession();
        session.setExpiry(expiryTime);
        session.setToken(jwtService.digest(token));
        session.setUser(user);

        userSessionRepo.save(session);

        return token;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SessionIdentity> identity(String token) {

        Optional<Claims> verified = jwtService.verifyToken(token);

        if (verified.isEmpty()) {
            return Optional.empty();
        }

        SessionIdentity identity = cache.load(
                jwtService.digest(token),
                this::fromDatabase
        );

        if (identity == null
                || identity.expiry() <= System.currentTimeMillis()
                || !identity.userId().toString()
                .equals(verified.get().getSubject())) {

            return Optional.empty();
        }

        return Optional.of(identity);
    }

    private SessionIdentity fromDatabase(String digest) {

        UserSession session = userSessionRepo.findByToken(digest)
                .orElse(null);

        if (session == null
                || session.getStatus() != Status.ACTIVE
                || session.getExpiry() <= System.currentTimeMillis()) {

            return null;
        }

        User user = session.getUser();

        if (user.getStatus() != Status.ACTIVE) {
            return null;
        }

        Set<String> roles = user.getRoleList()
                .stream()
                .filter(role -> role.getStatus() == Status.ACTIVE)
                .map(Role::getValue)
                .collect(Collectors.toUnmodifiableSet());

        return new SessionIdentity(
                user.getId(),
                roles,
                session.getExpiry()
        );
    }

    @Override
    @Transactional
    public void logout(String token) {

        if (token == null || token.isBlank()) {
            return;
        }

        String digest = jwtService.digest(token);

        userSessionRepo.findByToken(digest)
                .ifPresent(session ->
                        session.setStatus(Status.INACTIVE)
                );

        cache.revoke(digest);
    }

    @Override
    @Transactional
    public void revokeAllSessions(User user) {

        List<UserSession> sessions =
                userSessionRepo.findAllByUserAndStatus(
                        user,
                        Status.ACTIVE
                );

        for (UserSession session : sessions) {

            session.setStatus(Status.INACTIVE);

            cache.revoke(session.getToken());
        }
    }
}