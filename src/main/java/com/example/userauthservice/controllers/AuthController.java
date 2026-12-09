package com.example.userauthservice.controllers;

import com.example.userauthservice.dtos.LoginUserReqDto;
import com.example.userauthservice.dtos.LoginUserResDto;
import com.example.userauthservice.dtos.RegisterUserReqDto;
import com.example.userauthservice.dtos.RegisterUserResDto;
import com.example.userauthservice.mappers.UserMapper;
import com.example.userauthservice.services.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;
    private final UserMapper userMapper;

    public AuthController(AuthService authService, UserMapper userMapper){
        this.authService = authService;
        this.userMapper = userMapper;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public RegisterUserResDto registerUser (@Valid @RequestBody RegisterUserReqDto reqDto){
        return userMapper.UserToRegisterUserResDto(authService.registerUser(reqDto));
    }

    @PostMapping("/login")
    public LoginUserResDto login(@Valid @RequestBody LoginUserReqDto reqDto){
        return userMapper.UserToLoginUserResDto(authService.loginUser(reqDto));
    }
}
