package com.example.userauthservice.services;

import com.example.userauthservice.dtos.LoginUserReqDto;
import com.example.userauthservice.dtos.RegisterUserReqDto;
import com.example.userauthservice.models.User;
import org.antlr.v4.runtime.misc.Pair;

public interface IAuthService {
    User registerUser(RegisterUserReqDto reqDto);
    Pair<User, String> loginUser(LoginUserReqDto reqDto);
    Boolean validateToken(String token);
    void logout(String token);
    User getAuthenticatedUser(String token);
}
