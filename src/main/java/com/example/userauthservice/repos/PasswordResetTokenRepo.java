package com.example.userauthservice.repos;

import com.example.userauthservice.models.PasswordResetToken;
import com.example.userauthservice.models.Status;
import com.example.userauthservice.models.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PasswordResetTokenRepo extends JpaRepository<PasswordResetToken, UUID> {
    Optional<PasswordResetToken> findByTokenHash(String tokenHash);
    List<PasswordResetToken> findAllByUserAndStatus(User user, Status status);
}
