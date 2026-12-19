package com.example.userauthservice.repos;

import com.example.userauthservice.models.Status;
import com.example.userauthservice.models.User;
import com.example.userauthservice.models.UserSession;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;


import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserSessionRepo extends JpaRepository<UserSession, UUID> {
    @EntityGraph(attributePaths = {"user", "user.roleList"}) //query optimization
    Optional<UserSession> findByToken(String token);
    List<UserSession> findAllByUserAndStatus(User user, Status status);
}
