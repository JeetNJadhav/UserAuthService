package com.example.userauthservice.services.strategies;

import com.example.userauthservice.dtos.SocialUserDetails;
import com.example.userauthservice.exceptions.UnauthorizedException;
import com.example.userauthservice.models.AuthProvider;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Component;

@Component
public class GoogleLoginStrategy implements SocialLoginStrategy {

    @Override
    public AuthProvider getProvider() {

        return AuthProvider.GOOGLE;
    }

    @Override
    public SocialUserDetails extractUserDetails(OAuth2User user) {

        if(!(user instanceof OidcUser)) {
            throw new UnauthorizedException("Invalid Google identity");
        }

        OidcUser googleUser = (OidcUser) user;

        OidcIdToken id = googleUser.getIdToken();

        String subject = id.getSubject();
        String email = id.getEmail();

        if(subject == null || subject.isBlank()
                || email == null || email.isBlank()
                || id.getIssuer() == null
                || !Boolean.TRUE.equals(id.getEmailVerified())) {

            throw new UnauthorizedException(
                    "Unverified Google identity"
            );
        }

        return new SocialUserDetails(
                AuthProvider.GOOGLE,
                id.getIssuer().toString(),
                subject,
                email,
                id.getGivenName(),
                id.getFamilyName()
        );
    }
}