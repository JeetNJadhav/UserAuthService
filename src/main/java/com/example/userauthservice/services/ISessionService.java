package com.example.userauthservice.services;

import com.example.userauthservice.models.User;

import java.util.Optional;

public interface ISessionService {

    String createSession(User user);

    Optional<SessionIdentity> identity(String token);

    void logout(String token);

    void revokeAllSessions(User user);
}