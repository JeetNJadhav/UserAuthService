package com.example.userauthservice.repos;

import com.example.userauthservice.models.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UserRepo extends JpaRepository<User, UUID> {
    Optional<User> findByEmailId(String email);
    Optional<User> findById(UUID id);
    Optional<User> findByGoogleSubject(String subject);
}
