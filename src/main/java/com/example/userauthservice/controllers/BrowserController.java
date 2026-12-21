package com.example.userauthservice.controllers;

import com.example.userauthservice.services.SessionIdentity;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BrowserController {

    @GetMapping("/auth/csrf")
    public CsrfToken csrf(CsrfToken token) {
        return token;
    }

    // Kong uses POST for unsafe requests so Spring also validates the browser's CSRF token.
    @RequestMapping(path = "/internal/session", method = {RequestMethod.GET, RequestMethod.POST})
    public SessionIdentity session(
            @AuthenticationPrincipal SessionIdentity identity) {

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
