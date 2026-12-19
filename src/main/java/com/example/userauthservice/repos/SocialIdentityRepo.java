package com.example.userauthservice.repos;

import com.example.userauthservice.models.AuthProvider;
import com.example.userauthservice.models.SocialIdentity;
import com.example.userauthservice.models.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface SocialIdentityRepo
        extends JpaRepository<SocialIdentity, UUID> {

    Optional<SocialIdentity> findByProviderAndIssuerAndProviderUserId(
            AuthProvider provider,
            String issuer,
            String providerUserId
    );
    boolean existsByUser(User user);
}