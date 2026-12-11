package com.example.userauthservice.configs;

import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Getter
@Configuration
public class SessionProperties {

    @Value("${auth.session.duration-ms:86400000}")
    private long sessionDurationMs;

    // Page that receives the token, e.g. https://app.example.com/reset-password
    @Value("${auth.password-reset.url}")
    private String resetUrl;

    // Reset link lifetime (default 15 minutes)
    @Value("${auth.password-reset.expiry-ms:900000}")
    private long resetExpiryMs;

    @Value("${auth.password-reset.mail-from:no-reply@example.com}")
    private String mailFrom;
}
