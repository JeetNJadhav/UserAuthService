package com.example.userauthservice.services;

import com.example.userauthservice.models.User;
import io.jsonwebtoken.Claims;

import java.util.Optional;

public interface IJwtService {

    String generateToken(User user, long expiryTime);

    Optional<Claims> verifyToken(String token);

    String digest(String token);
}