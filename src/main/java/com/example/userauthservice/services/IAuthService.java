package com.example.userauthservice.services;

import com.example.userauthservice.dtos.LoginUserReqDto;
import com.example.userauthservice.dtos.RegisterUserReqDto;
import com.example.userauthservice.models.User;
import org.springframework.security.oauth2.core.user.OAuth2User;

public interface IAuthService {
    User registerUser(RegisterUserReqDto reqDto);
    LoginResult loginUser(LoginUserReqDto reqDto);
    Boolean validateToken(String token);
    void logout(String token);
    String loginSocial(String provider, OAuth2User oauthUser);
}
