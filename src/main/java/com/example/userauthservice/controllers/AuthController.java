package com.example.userauthservice.controllers;

import com.example.userauthservice.dtos.RegisterUserReqDto;
import com.example.userauthservice.dtos.RegisterUserResDto;
import com.example.userauthservice.mappers.UserMapper;
import com.example.userauthservice.services.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private AuthService authService;
    private UserMapper userMapper;

    public AuthController(AuthService authService, UserMapper userMapper){
        this.authService = authService;
        this.userMapper = userMapper;
    }

    @PostMapping("/register")
        public RegisterUserResDto registerUser (@Valid @RequestBody RegisterUserReqDto reqDto){
        return userMapper.UserToRegisterUserResDto(authService.registerUser(reqDto));
    }
}
