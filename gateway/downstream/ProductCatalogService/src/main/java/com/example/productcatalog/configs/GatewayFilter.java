package com.example.productcatalog.configs;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.UUID;

import static java.nio.charset.StandardCharsets.UTF_8;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class GatewayFilter extends OncePerRequestFilter {
    private final byte[] key;

    public GatewayFilter(@Value("${GATEWAY_KEY}") String secret) {
        if (secret.isBlank() || secret.length() < 32) {
            throw new IllegalArgumentException("Set a random GATEWAY_KEY of at least 32 characters");
        }
        key = secret.getBytes(UTF_8);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String path = request.getServletPath();
        String method = request.getMethod();
        if (("GET".equals(method) || "HEAD".equals(method))
                && path.matches("/(products(/[a-zA-Z0-9_-]+)?|categories)")) {
            chain.doFilter(request, response);
            return;
        }

        String supplied = request.getHeader("X-Gateway-Key");
        String user = request.getHeader("X-User-Id");
        if (supplied == null || !MessageDigest.isEqual(key, supplied.getBytes(UTF_8))
                || user == null || !user.matches("[a-fA-F0-9]{8}(-[a-fA-F0-9]{4}){3}-[a-fA-F0-9]{12}")) {
            response.setStatus(401);
            return;
        }

        String roles = request.getHeader("X-User-Roles");
        boolean admin = roles != null && Arrays.asList(roles.split(",")).contains("ROLE_ADMIN");
        boolean lookup = "POST".equals(method) && "/products/by-ids".equals(path);
        if (!lookup && !admin) {
            response.setStatus(403);
            return;
        }
        request.setAttribute("verifiedUserId", UUID.fromString(user));
        chain.doFilter(request, response);
    }
}
