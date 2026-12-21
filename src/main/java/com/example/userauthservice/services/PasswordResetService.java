package com.example.userauthservice.services;

import com.example.userauthservice.configs.SessionProperties;
import com.example.userauthservice.exceptions.InvalidResetTokenException;
import com.example.userauthservice.models.PasswordResetToken;
import com.example.userauthservice.models.Status;
import com.example.userauthservice.models.User;
import com.example.userauthservice.repos.PasswordResetTokenRepo;
import com.example.userauthservice.repos.UserRepo;
import com.google.common.hash.Hashing;
import lombok.AllArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;

@Service
@AllArgsConstructor
public class PasswordResetService {

    private final UserRepo userRepo;
    private final PasswordResetTokenRepo passwordResetTokenRepo;
    private final SessionProperties sessionProperties;
    private final ApplicationEventPublisher events;
    private final PasswordEncoder passwordEncoder;
    private final ISessionService sessionService;
    private final PasswordLoginPolicy passwordLoginPolicy;

    @Transactional
    public void requestPasswordReset(String emailId) {
        // Both flows acquire the user lock first, then touch reset tokens.
        Optional<User> eligible = userRepo.lockForReset(emailId).filter(passwordLoginPolicy::isAllowed);
        if (eligible.isEmpty()) {
            return;
        }
        User user = eligible.get();

        // Only the newest link is valid
        for (PasswordResetToken old : passwordResetTokenRepo.findAllByUserAndStatus(user, Status.ACTIVE)) {
            old.setStatus(Status.INACTIVE);
            passwordResetTokenRepo.save(old);
        }

        String rawToken = UUID.randomUUID().toString();

        String tokenHash = digest(rawToken);

        PasswordResetToken resetToken = new PasswordResetToken();

        resetToken.setTokenHash(tokenHash);
        resetToken.setExpiry(System.currentTimeMillis() + sessionProperties.getResetExpiryMs());
        resetToken.setUser(user);
        resetToken.setStatus(Status.ACTIVE);

        passwordResetTokenRepo.save(resetToken);

        events.publishEvent(new PasswordResetEmail(user.getEmailId(), rawToken));
    }

    @Transactional
    public void resetPassword(String token, String newPassword) {
        String tokenHash = digest(token);
        User user = userRepo.lockForResetToken(tokenHash)
                .filter(passwordLoginPolicy::isAllowed)
                .orElseThrow(this::invalidToken);

        PasswordResetToken resetToken = passwordResetTokenRepo.findByTokenHash(tokenHash)
                .filter(t -> t.getStatus() == Status.ACTIVE)
                .filter(t -> t.getExpiry() > System.currentTimeMillis())
                .filter(t -> user.getId().equals(t.getUser().getId()))
                .orElseThrow(this::invalidToken);

        user.setPassword(passwordEncoder.encode(newPassword));
        resetToken.setStatus(Status.INACTIVE);
        sessionService.revokeAllSessions(user);
    }

    private InvalidResetTokenException invalidToken() {
        return new InvalidResetTokenException("Invalid or expired reset link");
    }

    private String digest(String token) {
        return Hashing.sha256().hashString(token, StandardCharsets.UTF_8).toString();
    }
}
