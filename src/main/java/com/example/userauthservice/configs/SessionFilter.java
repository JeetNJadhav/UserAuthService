package com.example.userauthservice.configs;

import com.example.userauthservice.services.AuthService;
import com.example.userauthservice.services.IAuthService;
import com.example.userauthservice.services.SessionCache;

import com.example.userauthservice.services.SessionIdentity;
import jakarta.servlet.*;
import jakarta.servlet.http.*;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.WebUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SessionFilter extends OncePerRequestFilter {

    private final IAuthService authService;
    private final byte[] internalKey;

    public SessionFilter(
            IAuthService authService,
            String internalKey) {

        this.authService = authService;

        if (internalKey.length() < 32) {
            throw new IllegalArgumentException(
                    "Set a random INTERNAL_KEY"
            );
        }

        this.internalKey =
                internalKey.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected boolean shouldNotFilter(
            HttpServletRequest request) {

        String path = getPath(request);

        return !path.startsWith("/users/")
                && !path.equals("/internal/session");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain chain
    ) throws ServletException, IOException {

        String token = extractToken(request);

        Optional<SessionIdentity> identity =
                authService.identity(token);

        SecurityContext context =
                SecurityContextHolder.createEmptyContext();

        if (identity.isPresent()) {
            context.setAuthentication(
                    createAuthentication(identity.get())
            );
        }

        SecurityContextHolder.setContext(context);

        chain.doFilter(request, response);
    }

    private String extractToken(HttpServletRequest request) {

        if (getPath(request).equals("/internal/session")) {
            return extractInternalToken(request);
        }

        Cookie cookie = WebUtils.getCookie(
                request,
                SessionCookieFactory.COOKIE_NAME
        );

        return cookie != null ? cookie.getValue() : null;
    }

    private String extractInternalToken(
            HttpServletRequest request) {

        String providedKey =
                request.getHeader("X-Service-Key");

        String authorization =
                request.getHeader("Authorization");

        if (!isValidInternalKey(providedKey)) {
            return null;
        }

        if (authorization == null
                || !authorization.startsWith("Bearer ")) {
            return null;
        }

        return authorization.substring(7);
    }

    private boolean isValidInternalKey(String providedKey) {

        if (providedKey == null) {
            return false;
        }

        return MessageDigest.isEqual(
                internalKey,
                providedKey.getBytes(StandardCharsets.UTF_8)
        );
    }

    private UsernamePasswordAuthenticationToken createAuthentication(
            SessionIdentity identity) {

        List<SimpleGrantedAuthority> authorities =
                new ArrayList<>();

        for (String role : identity.roles()) {
            authorities.add(
                    new SimpleGrantedAuthority(role)
            );
        }

        return UsernamePasswordAuthenticationToken.authenticated(
                identity,
                null,
                authorities
        );
    }

    private String getPath(HttpServletRequest request) {

        String path = request.getServletPath();

        if (path.isEmpty()) {
            path = request.getRequestURI();
        }

        return path;
    }
}