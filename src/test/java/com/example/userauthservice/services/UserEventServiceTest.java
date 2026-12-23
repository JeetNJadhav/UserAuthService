package com.example.userauthservice.services;

import com.example.userauthservice.dtos.RegisterUserReqDto;
import com.example.userauthservice.dtos.SocialUserDetails;
import com.example.userauthservice.events.UserEvent;
import com.example.userauthservice.exceptions.EmailAlreadyInUseException;
import com.example.userauthservice.mappers.UserMapper;
import com.example.userauthservice.models.*;
import com.example.userauthservice.repos.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static com.example.userauthservice.events.UserEvent.Type.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UserEventServiceTest {
    private final List<UserEvent> events = new ArrayList<>();
    private final UserRepo users = mock(UserRepo.class);
    private final SocialIdentityRepo identities = mock(SocialIdentityRepo.class);
    private final RoleRepo roles = mock(RoleRepo.class);
    private final RegistrationService registration = new RegistrationService(users, roles,
            mock(PasswordEncoder.class), new UserMapper(), identities, e -> events.add((UserEvent) e));

    UserEventServiceTest() {
        when(roles.findByValue("ROLE_USER")).thenReturn(Optional.of(new Role()));
        when(users.save(any(User.class))).thenAnswer(call -> {
            User user = call.getArgument(0);
            user.setId(UUID.randomUUID());
            return user;
        });
    }

    @Test
    void emailSignupAndDuplicateProduceOneRegistration() {
        var request = new RegisterUserReqDto();
        request.setEmailId("demo@example.com");
        request.setPassword("test-only");
        var user = registration.registerUser(request);
        when(users.findByEmailId(request.getEmailId())).thenReturn(Optional.of(user));
        assertThrows(EmailAlreadyInUseException.class, () -> registration.registerUser(request));
        assertEquals(1, events.size());
        assertEquals(USER_REGISTERED, events.get(0).eventType());
        assertEquals(user.getId(), events.get(0).userId());
        assertEquals(request.getEmailId(), events.get(0).emailId());
    }

    @Test
    void repeatGoogleLoginSkipsRegistration() {
        var details = new SocialUserDetails(AuthProvider.GOOGLE, "issuer", "subject",
                "demo@example.com", "First", "Last");
        User user = registration.findOrRegisterSocialUser(details);
        var identity = new SocialIdentity();
        identity.setUser(user);
        when(identities.findByProviderAndIssuerAndProviderUserId(AuthProvider.GOOGLE,
                "issuer", "subject")).thenReturn(Optional.of(identity));
        assertSame(user, registration.findOrRegisterSocialUser(details));
        assertEquals(1, events.size());
        assertEquals(USER_REGISTERED, events.get(0).eventType());
        assertEquals(user.getId(), events.get(0).userId());
    }

    @Test
    void migratingAnExistingGoogleAccountDoesNotRegisterAgain() {
        var details = new SocialUserDetails(AuthProvider.GOOGLE, "issuer", "legacy",
                "existing@example.com", "Existing", "User");
        User existing = new User();
        when(users.findByGoogleSubject("legacy")).thenReturn(Optional.of(existing));
        assertSame(existing, registration.findOrRegisterSocialUser(details));
        assertTrue(events.isEmpty());
        verify(users, never()).save(any(User.class));
    }
}
