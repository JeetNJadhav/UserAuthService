package com.example.userauthservice.services;

import com.example.userauthservice.configs.SessionProperties;
import com.example.userauthservice.exceptions.InvalidResetTokenException;
import com.example.userauthservice.models.PasswordResetToken;
import com.example.userauthservice.models.Status;
import com.example.userauthservice.models.User;
import com.example.userauthservice.models.UserSession;
import com.example.userauthservice.repos.PasswordResetTokenRepo;
import com.example.userauthservice.repos.UserRepo;
import com.example.userauthservice.repos.UserSessionRepo;
import com.google.common.hash.Hashing;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;

@Service
public class PasswordResetService implements IPasswordResetService {

    private final UserRepo userRepo;
    private final PasswordResetTokenRepo passwordResetTokenRepo;
    private final SessionProperties sessionProperties;
    private final JavaMailSender mailSender;
    private final PasswordEncoder passwordEncoder;
    private final UserSessionRepo userSessionRepo;

    public PasswordResetService(
            UserRepo userRepo,
            PasswordResetTokenRepo passwordResetTokenRepo,
            SessionProperties sessionProperties,
            JavaMailSender mailSender,
            PasswordEncoder passwordEncoder,
            UserSessionRepo userSessionRepo
    ){
        this.userRepo=userRepo;
        this.passwordResetTokenRepo = passwordResetTokenRepo;
        this.sessionProperties = sessionProperties;
        this.mailSender = mailSender;
        this.passwordEncoder = passwordEncoder;
        this.userSessionRepo = userSessionRepo;
    }

    @Override
    @Transactional
    public void requestPasswordReset(String emailId) {
        Optional<User> userDb = userRepo.findByEmailId(emailId);
        // Do not reveal whether the email is registered
        if(userDb.isEmpty()) return;

        User user = userDb.get();

        // Only the newest link is valid
        for (PasswordResetToken old : passwordResetTokenRepo.findAllByUserAndStatus(user, Status.ACTIVE)) {
            old.setStatus(Status.INACTIVE);
            passwordResetTokenRepo.save(old);
        }

        String rawToken = UUID.randomUUID().toString();

        String tokenHash = Hashing.sha256()
                .hashString(rawToken, StandardCharsets.UTF_8)
                .toString();

        PasswordResetToken resetToken = new PasswordResetToken();

        resetToken.setTokenHash(tokenHash);
        resetToken.setExpiry(System.currentTimeMillis() + sessionProperties.getResetExpiryMs());
        resetToken.setUser(user);
        resetToken.setStatus(Status.ACTIVE);

        passwordResetTokenRepo.save(resetToken);

        String link = sessionProperties.getResetUrl() + "?token=" + URLEncoder.encode(rawToken, StandardCharsets.UTF_8);

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(sessionProperties.getMailFrom());
        message.setTo(user.getEmailId());
        message.setSubject("Reset your password");
        message.setText("Use the link below to reset your password. It expires in "
                + (sessionProperties.getResetExpiryMs() / 60000) + " minutes and can be used once.\n\n" + link
                + "\n\nIf you did not request this, you can ignore this email.");
        mailSender.send(message);
    }

    @Override
    public void resetPassword(String token, String newPassword) {

        String tokenHash = Hashing.sha256()
                .hashString(token, StandardCharsets.UTF_8)
                .toString();

        PasswordResetToken resetToken = passwordResetTokenRepo.findByTokenHash(tokenHash)
                .orElseThrow(() -> new InvalidResetTokenException("Invalid or expired reset link"));

        if(resetToken.getStatus() == Status.INACTIVE
                || resetToken.getExpiry() <= System.currentTimeMillis()){
            throw new InvalidResetTokenException("Invalid or expired reset link");
        }

        User user = resetToken.getUser();
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepo.save(user);

        // Link is single use
        resetToken.setStatus(Status.INACTIVE);
        passwordResetTokenRepo.save(resetToken);

        // Log the user out everywhere after a password change
        for (UserSession session : userSessionRepo.findAllByUserAndStatus(user, Status.ACTIVE)) {
            session.setStatus(Status.INACTIVE);
            userSessionRepo.save(session);
        }
    }
}
