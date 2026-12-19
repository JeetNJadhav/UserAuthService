package com.example.userauthservice.configs;

import com.example.userauthservice.services.IAuthService;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.*;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;

import com.example.userauthservice.services.AuthService;

import javax.crypto.SecretKey;
import java.util.Base64;

@Configuration
public class AuthConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecretKey secretKey(
            @Value("${JWT_KEY_BASE64}") String key) {

        byte[] bytes = Base64.getDecoder().decode(key);

        if (bytes.length != 32) {
            throw new IllegalArgumentException(
                    "Expected 32 JWT key bytes"
            );
        }

        return Keys.hmacShaKeyFor(bytes);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            ClientRegistrationRepository registrations,
            IAuthService authService,
            SocialLoginHandler googleLoginHandler,
            @Value("${INTERNAL_KEY}") String internalKey
    ) throws Exception {

        // 1. Disable unused default functionality
        http.requestCache(cache -> cache.disable());
        http.logout(logout -> logout.disable());

        // 2. Register our authentication filter
        http.addFilterBefore(
                new SessionFilter(authService, internalKey),
                AnonymousAuthenticationFilter.class
        );

        // 3. Return 401 for unauthenticated requests
        http.exceptionHandling(exception ->
                exception.authenticationEntryPoint(
                        new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)
                )
        );

        // 4. Configure endpoint permissions
        http.authorizeHttpRequests(auth -> auth

                .requestMatchers(
                        "/auth/register",
                        "/auth/login",
                        "/auth/logout",
                        "/auth/validate",
                        "/auth/csrf",
                        "/auth/signin",
                        "/auth/password-reset/**",
                        "/oauth2/authorization/google",
                        "/login/oauth2/code/google",
                        "/error"
                ).permitAll()

                .requestMatchers(
                        "/users/me",
                        "/internal/session"
                ).authenticated()

                .requestMatchers("/users/*").hasRole("ADMIN")

                .anyRequest().denyAll()
        );

        // 5. Configure Google OAuth
        configureGoogleLogin(
                http,
                registrations,
                googleLoginHandler
        );

        return http.build();
    }

    private void configureGoogleLogin(
            HttpSecurity http,
            ClientRegistrationRepository registrations,
            SocialLoginHandler handler
    ) throws Exception {

        DefaultOAuth2AuthorizationRequestResolver resolver =
                new DefaultOAuth2AuthorizationRequestResolver(
                        registrations,
                        "/oauth2/authorization"
                );

        resolver.setAuthorizationRequestCustomizer(
                OAuth2AuthorizationRequestCustomizers.withPkce()
        );

        http.oauth2Login(oauth -> oauth

                .authorizedClientRepository(
                        new HttpSessionOAuth2AuthorizedClientRepository()
                )

                .authorizationEndpoint(endpoint ->
                        endpoint.authorizationRequestResolver(resolver)
                )

                .successHandler(handler)
                .failureHandler(handler)
        );
    }
}