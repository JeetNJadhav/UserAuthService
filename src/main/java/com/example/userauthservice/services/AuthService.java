package com.example.userauthservice.services;

import com.example.userauthservice.dtos.LoginUserReqDto;
import com.example.userauthservice.dtos.RegisterUserReqDto;
import com.example.userauthservice.dtos.SocialUserDetails;
import com.example.userauthservice.exceptions.EmailAlreadyInUseException;
import com.example.userauthservice.exceptions.InvalidCredentialsException;
import com.example.userauthservice.exceptions.UnauthorizedException;
import com.example.userauthservice.models.Status;
import com.example.userauthservice.models.User;
import com.example.userauthservice.repos.SocialIdentityRepo;
import com.example.userauthservice.repos.UserRepo;
import com.example.userauthservice.services.strategies.SocialLoginStrategy;
import lombok.AllArgsConstructor;
import org.antlr.v4.runtime.misc.Pair;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@AllArgsConstructor
public class AuthService implements IAuthService {

    private final UserRepo userRepo;
    private final PasswordEncoder passwordEncoder;
    private final IRegistrationService registrationService;
    private final ISessionService sessionService;
    private final List<SocialLoginStrategy> socialLoginStrategies;
    private final SocialIdentityRepo socialIdentityRepo;

    @Override
    public User registerUser(RegisterUserReqDto reqDto) {

        return registrationService.registerUser(reqDto);
    }

    @Override
    @Transactional
    public Pair<User, String> loginUser(LoginUserReqDto reqDto) {

        Optional<User> userDb = userRepo.findByEmailId(reqDto.getEmailId());

        if(userDb.isEmpty())
            throw new InvalidCredentialsException("Invalid email or password");

        User user = userDb.get();

        if (user.getStatus() != Status.ACTIVE
                || user.getGoogleSubject() != null
                || socialIdentityRepo.existsByUser(user)
                || !passwordEncoder.matches(
                reqDto.getPassword(), user.getPassword())) {

            throw new InvalidCredentialsException(
                    "Invalid email or password"
            );
        }

        String token = sessionService.createSession(userDb.get());

        return new Pair<>(userDb.get(), token);
    }

    @Override
    public void logout(String token) {

        sessionService.logout(token);
    }

    @Override
    public Boolean validateToken(String token) {

        return identity(token).isPresent();
    }

    @Override
    public Optional<SessionIdentity> identity(String token) {

        return sessionService.identity(token);
    }
    @Override
    @Transactional
    public String loginSocial(String provider, OAuth2User oauthUser) {

        SocialUserDetails details = null;

        for(SocialLoginStrategy strategy : socialLoginStrategies) {

            if(strategy.getProvider().name().equalsIgnoreCase(provider)) {

                details = strategy.extractUserDetails(oauthUser);
                break;
            }
        }

        if(details == null) {

            throw new UnauthorizedException(
                    "Unsupported social login provider"
            );
        }

        User user = registrationService.findOrRegisterSocialUser(details);

        if(user.getStatus() != Status.ACTIVE) {

            throw new UnauthorizedException("Inactive user");
        }

        return sessionService.createSession(user);
    }

}