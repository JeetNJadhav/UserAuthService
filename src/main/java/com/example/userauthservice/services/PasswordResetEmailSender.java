package com.example.userauthservice.services;

import com.example.userauthservice.configs.SessionProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

record PasswordResetEmail(String email, String token) {
    @Override
    public String toString() {
        return "PasswordResetEmail[redacted]";
    }
}

@Component
@RequiredArgsConstructor
public class PasswordResetEmailSender {
    private final JavaMailSender mailSender;
    private final SessionProperties sessionProperties;

    @TransactionalEventListener
    public void send(PasswordResetEmail event) {
        String link = sessionProperties.getResetUrl() + "?token=" + URLEncoder.encode(event.token(), StandardCharsets.UTF_8);

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(sessionProperties.getMailFrom());
        message.setTo(event.email());
        message.setSubject("Reset your password");
        message.setText("Use the link below to reset your password. It expires in "
                + (sessionProperties.getResetExpiryMs() / 60000) + " minutes and can be used once.\n\n" + link
                + "\n\nIf you did not request this, you can ignore this email.");
        mailSender.send(message);
    }
}
