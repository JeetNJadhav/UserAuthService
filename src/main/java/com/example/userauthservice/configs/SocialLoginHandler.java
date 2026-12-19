package com.example.userauthservice.configs;

import com.example.userauthservice.services.AuthService;
import com.example.userauthservice.exceptions.EmailAlreadyInUseException;
import com.example.userauthservice.exceptions.UnauthorizedException;

import com.example.userauthservice.services.IAuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class SocialLoginHandler implements
        AuthenticationSuccessHandler,
        AuthenticationFailureHandler {

    private final IAuthService authService;
    private final SessionCookieFactory cookieFactory;
    private final SessionProperties sessionProperties;
    private final String publicUrl;

    public SocialLoginHandler(
            IAuthService authService,
            SessionCookieFactory cookieFactory,
            SessionProperties sessionProperties,
            @Value("${app.public-url}") String publicUrl
    ) {
        this.authService = authService;
        this.cookieFactory = cookieFactory;
        this.sessionProperties = sessionProperties;
        this.publicUrl = publicUrl;
    }

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication
    ) throws IOException {

//        OidcUser googleUser =
//                (OidcUser) authentication.getPrincipal();

        clearTemporarySession(request);

        try {

            if(!(authentication instanceof OAuth2AuthenticationToken)) {

                throw new UnauthorizedException("Invalid social authentication");
            }

            OAuth2AuthenticationToken oauthToken =
                    (OAuth2AuthenticationToken) authentication;

            String provider = oauthToken.getAuthorizedClientRegistrationId();

            OAuth2User oauthUser = oauthToken.getPrincipal();

            String token = authService.loginSocial(provider, oauthUser);

//            String token = authService.loginGoogle(
//                    googleUser.getIdToken()
//            );

            response.addHeader(
                    "Set-Cookie",
                    cookieFactory.create(
                            token,
                            sessionProperties.getSessionDurationMs()
                    ).toString()
            );

            response.sendRedirect(publicUrl + "/users/me");

        } catch (EmailAlreadyInUseException exception) {

            response.sendRedirect(
                    publicUrl + "/auth/signin?error=existing"
            );

        } catch (UnauthorizedException exception) {

            response.sendRedirect(
                    publicUrl + "/auth/signin?error=denied"
            );
        }
    }

    @Override
    public void onAuthenticationFailure(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException exception
    ) throws IOException {

        clearTemporarySession(request);

        response.sendRedirect(
                publicUrl + "/auth/signin?error=google"
        );
    }

    private void clearTemporarySession(
            HttpServletRequest request) {

        SecurityContextHolder.clearContext();

        HttpSession session = request.getSession(false);

        if (session != null) {
            session.invalidate();
        }
    }
}