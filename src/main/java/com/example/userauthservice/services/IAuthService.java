package com.example.userauthservice.services;

import com.example.userauthservice.dtos.LoginUserReqDto;
import com.example.userauthservice.dtos.RegisterUserReqDto;
import com.example.userauthservice.models.User;

public interface IAuthService {
    User registerUser(RegisterUserReqDto reqDto);
    User loginUser(LoginUserReqDto reqDto);
}
