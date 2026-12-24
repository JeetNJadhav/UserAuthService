package com.example.userauthservice.services;

import com.example.userauthservice.configs.SessionProperties;
import com.example.userauthservice.dtos.LoginUserReqDto;
import com.example.userauthservice.dtos.SocialUserDetails;
import com.example.userauthservice.exceptions.InvalidCredentialsException;
import com.example.userauthservice.exceptions.InvalidResetTokenException;
import com.example.userauthservice.exceptions.UnauthorizedException;
import com.example.userauthservice.mappers.UserMapper;
import com.example.userauthservice.models.*;
import com.example.userauthservice.repos.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthRegressionTest {
    private final UserRepo users = mock(UserRepo.class);
    private final SocialIdentityRepo identities = mock(SocialIdentityRepo.class);
    private final PasswordResetTokenRepo tokens = mock(PasswordResetTokenRepo.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private final ISessionService sessions = mock(ISessionService.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final PasswordLoginPolicy policy = new PasswordLoginPolicy(identities);
    private final PasswordResetService resets = new PasswordResetService(
            users, tokens, mock(SessionProperties.class), events, encoder, sessions, policy);
    private final AuthService auth = new AuthService(users, encoder,
            mock(IRegistrationService.class), sessions, List.of(), policy);
    private final User user = new User();
    private final LoginUserReqDto login = new LoginUserReqDto();

    @BeforeEach
    void setUp() {
        user.setId(UUID.randomUUID());
        user.setEmailId("user@example.com");
        user.setPassword("encoded");
        login.setEmailId(user.getEmailId());
        login.setPassword("password");
        when(users.findByEmailId(user.getEmailId())).thenReturn(Optional.of(user));
        when(users.lockForReset(user.getEmailId())).thenReturn(Optional.of(user));
        when(users.lockForResetToken(anyString())).thenReturn(Optional.of(user));
    }

    @Test
    void localLoginCreatesSessionAndRedactsToken() {
        when(encoder.matches("password", "encoded")).thenReturn(true);
        when(sessions.createSession(user)).thenReturn("sensitive");
        LoginResult result = auth.loginUser(login);
        assertSame(user, result.user());
        assertEquals("sensitive", result.token());
        assertFalse(result.toString().contains(result.token()));
    }

    @Test
    void disabledAccountCannotUsePasswordFlows() {
        user.setStatus(Status.INACTIVE);
        assertPasswordFlowsDenied();
    }

    @Test
    void legacyGoogleAccountCannotUsePasswordFlows() {
        user.setGoogleSubject("subject");
        assertPasswordFlowsDenied();
    }

    @Test
    void linkedSocialAccountCannotUsePasswordFlows() {
        when(identities.existsByUser(user)).thenReturn(true);
        assertPasswordFlowsDenied();
    }

    private void assertPasswordFlowsDenied() {
        assertThrows(InvalidCredentialsException.class, () -> auth.loginUser(login));
        resets.requestPasswordReset(user.getEmailId());
        assertThrows(InvalidResetTokenException.class, () -> resets.resetPassword("link", "new"));
        verifyNoInteractions(tokens, encoder, sessions, events);
    }

    @Test
    void disabledSocialIdentityCannotSignInEvenWhenUserIsActive() {
        RegistrationService registration = new RegistrationService(users, mock(RoleRepo.class),
                encoder, mock(UserMapper.class), identities, events);
        SocialIdentity identity = new SocialIdentity();
        identity.setUser(user);
        identity.setStatus(Status.INACTIVE);
        SocialUserDetails details = new SocialUserDetails(AuthProvider.GOOGLE, "issuer",
                "subject", user.getEmailId(), "First", "Last");
        when(identities.findByProviderAndIssuerAndProviderUserId(AuthProvider.GOOGLE,
                "issuer", "subject")).thenReturn(Optional.of(identity));
        assertThrows(UnauthorizedException.class, () -> registration.findOrRegisterSocialUser(details));
        verify(identities, never()).save(any());
    }

    @Test
    void newRequestInvalidatesPreviousLinkAndPublishesEmail() {
        PasswordResetToken old = new PasswordResetToken();
        when(tokens.findAllByUserAndStatus(user, Status.ACTIVE)).thenReturn(List.of(old));
        resets.requestPasswordReset(user.getEmailId());
        assertEquals(Status.INACTIVE, old.getStatus());
        verify(events).publishEvent(any(PasswordResetEmail.class));
    }

    @Test
    void resetConsumesLinkAndRevokesSessionsExactlyOnce() {
        PasswordResetToken link = new PasswordResetToken();
        link.setUser(user);
        link.setExpiry(Long.MAX_VALUE);
        when(tokens.findByTokenHash(anyString())).thenReturn(Optional.of(link));
        when(encoder.encode("new")).thenReturn("new-hash");
        resets.resetPassword("link", "new");
        assertEquals("new-hash", user.getPassword());
        assertEquals(Status.INACTIVE, link.getStatus());
        assertThrows(InvalidResetTokenException.class, () -> resets.resetPassword("link", "again"));
        verify(sessions).revokeAllSessions(user);
        verify(encoder, never()).encode("again");
    }

    @Test
    void expiredLinkCannotChangePassword() {
        PasswordResetToken link = new PasswordResetToken();
        link.setExpiry(0L);
        when(tokens.findByTokenHash(anyString())).thenReturn(Optional.of(link));
        assertThrows(InvalidResetTokenException.class, () -> resets.resetPassword("link", "new"));
        verifyNoInteractions(encoder, sessions);
    }
}
