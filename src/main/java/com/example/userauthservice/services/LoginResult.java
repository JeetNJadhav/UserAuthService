package com.example.userauthservice.services;

import com.example.userauthservice.models.User;

public record LoginResult(User user, String token) {
    @Override
    public String toString() {
        return "LoginResult[redacted]";
    }
}
