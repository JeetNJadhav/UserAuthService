package com.example.userauthservice.repos;

import com.example.userauthservice.models.UserSession;
import org.springframework.data.jpa.repository.JpaRepository;


import java.util.Optional;
import java.util.UUID;

public interface UserSessionRepo extends JpaRepository<UserSession, UUID> {
    Optional<UserSession> findByToken(String token);
}
