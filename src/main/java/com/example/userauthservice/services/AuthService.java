package com.example.userauthservice.services;

import com.example.userauthservice.dtos.LoginUserReqDto;
import com.example.userauthservice.dtos.RegisterUserReqDto;
import com.example.userauthservice.dtos.SocialUserDetails;
import com.example.userauthservice.exceptions.InvalidCredentialsException;
import com.example.userauthservice.exceptions.UnauthorizedException;
import com.example.userauthservice.models.Status;
import com.example.userauthservice.models.User;
import com.example.userauthservice.repos.UserRepo;
import com.example.userauthservice.services.strategies.SocialLoginStrategy;
import lombok.AllArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@AllArgsConstructor
public class AuthService implements IAuthService {

    private final UserRepo userRepo;
    private final PasswordEncoder passwordEncoder;
    private final IRegistrationService registrationService;
    private final ISessionService sessionService;
    private final List<SocialLoginStrategy> socialLoginStrategies;
    private final PasswordLoginPolicy passwordLoginPolicy;

    @Override
    public User registerUser(RegisterUserReqDto reqDto) {

        return registrationService.registerUser(reqDto);
    }

    @Override
    @Transactional
    public LoginResult loginUser(LoginUserReqDto reqDto) {
        User user = userRepo.findByEmailId(reqDto.getEmailId())
                .orElseThrow(() -> new InvalidCredentialsException("Invalid email or password"));

        if (!passwordLoginPolicy.isAllowed(user)
                || !passwordEncoder.matches(reqDto.getPassword(), user.getPassword())) {
            throw new InvalidCredentialsException("Invalid email or password");
        }

        return new LoginResult(user, sessionService.createSession(user));
    }

    @Override
    public void logout(String token) {

        sessionService.logout(token);
    }

    @Override
    public Boolean validateToken(String token) {

        return sessionService.identity(token).isPresent();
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