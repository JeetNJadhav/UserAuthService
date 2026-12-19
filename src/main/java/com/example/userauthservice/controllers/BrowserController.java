package com.example.userauthservice.controllers;

import com.example.userauthservice.services.SessionCache;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BrowserController {

    @GetMapping("/auth/csrf")
    public CsrfToken csrf(CsrfToken token) {
        return token;
    }

    @GetMapping("/internal/session")
    public SessionCache.Identity session(
            @AuthenticationPrincipal SessionCache.Identity identity) {

        return identity;
    }

    @GetMapping("/auth/signin")
    public ResponseEntity<String> signin() {

        return ResponseEntity.ok()
                .contentType(MediaType.TEXT_HTML)
                .body("""
                    <a href="/oauth2/authorization/google">
                        Continue with Google
                    </a>
                    """);
    }
}