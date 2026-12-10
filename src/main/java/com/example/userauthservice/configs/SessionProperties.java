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
}
