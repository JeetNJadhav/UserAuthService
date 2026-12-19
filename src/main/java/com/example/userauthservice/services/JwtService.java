package com.example.userauthservice.services;

import com.example.userauthservice.models.Role;
import com.example.userauthservice.models.Status;
import com.example.userauthservice.models.User;
import com.google.common.hash.Hashing;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Service
@RequiredArgsConstructor
public class JwtService implements IJwtService{

    private final SecretKey secretKey;

    @Override
    public String generateToken(User user, long expiryTime) {

        //Token Generation
        long currentTime = System.currentTimeMillis();

        Map<String,Object> claims = new HashMap<>();
        claims.put("user_id", user.getId());
        claims.put("generated_by","scaler");
        List<String> roles = new ArrayList<>();
        for (Role role : user.getRoleList()) {
            if(role.getStatus() == Status.ACTIVE) roles.add(role.getValue());
        }
        claims.put("access",roles);

        String token = Jwts.builder()
                .claims(claims)
                .id(UUID.randomUUID().toString())
                .subject(user.getId().toString())
                .issuedAt(new Date(currentTime))
                .expiration(new Date(expiryTime))
                .signWith(secretKey)
                .compact();

        return token;
    }

    @Override
    public Optional<Claims> verifyToken(String token) {

        if (token == null || token.isBlank()) {
            return Optional.empty();
        }

        try {
            Jws<Claims> signed = Jwts.parser()
                    .verifyWith(secretKey)
                    .build()
                    .parseSignedClaims(token);

            Claims claims = signed.getPayload();

            if (!"HS256".equals(signed.getHeader().getAlgorithm())
                    || claims.getExpiration() == null) {
                return Optional.empty();
            }

            return Optional.of(claims);

        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    @Override
    public String digest(String token) {
        return Hashing.sha256()
                .hashString(token, StandardCharsets.UTF_8)
                .toString();
    }
}