package com.example.userauthservice.services.strategies;

import com.example.userauthservice.dtos.SocialUserDetails;
import com.example.userauthservice.models.AuthProvider;
import org.springframework.security.oauth2.core.user.OAuth2User;

public interface SocialLoginStrategy {

    AuthProvider getProvider();

    SocialUserDetails extractUserDetails(OAuth2User user);
}