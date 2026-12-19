package com.example.userauthservice.services;

import com.example.userauthservice.dtos.LoginUserReqDto;
import com.example.userauthservice.dtos.RegisterUserReqDto;
import com.example.userauthservice.models.User;
import org.antlr.v4.runtime.misc.Pair;
import org.springframework.security.oauth2.core.user.OAuth2User;

import java.util.Optional;

public interface IAuthService {
    User registerUser(RegisterUserReqDto reqDto);
    Pair<User, String> loginUser(LoginUserReqDto reqDto);
    Boolean validateToken(String token);
    void logout(String token);
    Optional<SessionIdentity> identity(String token);
    String loginSocial(String provider, OAuth2User oauthUser);
}
