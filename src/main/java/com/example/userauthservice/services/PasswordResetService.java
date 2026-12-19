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
import java.util.List;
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
    private final SessionCache cache;

    public PasswordResetService(
            UserRepo userRepo,
            PasswordResetTokenRepo passwordResetTokenRepo,
            SessionProperties sessionProperties,
            JavaMailSender mailSender,
            PasswordEncoder passwordEncoder,
            UserSessionRepo userSessionRepo,
            SessionCache cache
    ){
        this.userRepo=userRepo;
        this.passwordResetTokenRepo = passwordResetTokenRepo;
        this.sessionProperties = sessionProperties;
        this.mailSender = mailSender;
        this.passwordEncoder = passwordEncoder;
        this.userSessionRepo = userSessionRepo;
        this.cache = cache;
    }

    @Override
    @Transactional
    public void requestPasswordReset(String emailId) {
        Optional<User> userDb = userRepo.findByEmailId(emailId);
        // Do not reveal whether the email is registered
        if (userDb.isEmpty()
                || userDb.get().getGoogleSubject() != null) {
            return;
        }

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
    @Transactional
    public void resetPassword(String token, String newPassword) {

        // 1. Hash the received reset token
        String tokenHash = Hashing.sha256()
                .hashString(token, StandardCharsets.UTF_8)
                .toString();

        // 2. Retrieve the reset token from MySQL
        PasswordResetToken resetToken = passwordResetTokenRepo
                .findByTokenHash(tokenHash)
                .orElseThrow(() -> new InvalidResetTokenException(
                        "Invalid or expired reset link"
                ));

        // 3. Validate token status and expiry
        if (resetToken.getStatus() != Status.ACTIVE
                || resetToken.getExpiry() <= System.currentTimeMillis()) {

            throw new InvalidResetTokenException(
                    "Invalid or expired reset link"
            );
        }

        // 4. Update the user's password
        User user = resetToken.getUser();

        user.setPassword(passwordEncoder.encode(newPassword));

        userRepo.save(user);

        // 5. Invalidate the password reset token
        resetToken.setStatus(Status.INACTIVE);

        passwordResetTokenRepo.save(resetToken);

        // 6. Retrieve all active sessions
        List<UserSession> sessions =
                userSessionRepo.findAllByUserAndStatus(
                        user,
                        Status.ACTIVE
                );

        // 7. Invalidate MySQL sessions and revoke cached sessions
        for (UserSession session : sessions) {

            session.setStatus(Status.INACTIVE);

            userSessionRepo.save(session);

            cache.revoke(session.getToken());
        }
    }
}
