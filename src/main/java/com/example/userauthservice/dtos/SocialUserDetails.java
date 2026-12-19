package com.example.userauthservice.dtos;

import com.example.userauthservice.models.AuthProvider;


public record SocialUserDetails(
        AuthProvider provider,
        String issuer,
        String providerUserId,
        String email,
        String firstName,
        String lastName
) {}

