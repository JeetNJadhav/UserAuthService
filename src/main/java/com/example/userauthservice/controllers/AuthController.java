package com.example.userauthservice.controllers;

import com.example.userauthservice.configs.SessionCookieFactory;
import com.example.userauthservice.configs.SessionProperties;
import com.example.userauthservice.dtos.*;
import com.example.userauthservice.mappers.UserMapper;
import com.example.userauthservice.models.User;
import com.example.userauthservice.services.AuthService;
import jakarta.validation.Valid;
import org.antlr.v4.runtime.misc.Pair;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;
    private final UserMapper userMapper;
    private final SessionProperties sessionProperties;
    private final SessionCookieFactory sessionCookieFactory;

    public AuthController(AuthService authService, UserMapper userMapper,
                          SessionProperties sessionProperties, SessionCookieFactory sessionCookieFactory){
        this.authService = authService;
        this.userMapper = userMapper;
        this.sessionProperties = sessionProperties;
        this.sessionCookieFactory = sessionCookieFactory;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public RegisterUserResDto registerUser (@Valid @RequestBody RegisterUserReqDto reqDto){
        return userMapper.UserToRegisterUserResDto(authService.registerUser(reqDto));
    }

    @PostMapping("/login")
    public ResponseEntity<LoginUserResDto> login(@Valid @RequestBody LoginUserReqDto reqDto){
        Pair<User, String> userDetails = authService.loginUser(reqDto);

        HttpHeaders headers = new HttpHeaders();

        headers.add(HttpHeaders.SET_COOKIE,
                sessionCookieFactory.create(userDetails.b, sessionProperties.getSessionDurationMs()).toString());

        return ResponseEntity.status(HttpStatus.OK).headers(headers).body(userMapper.UserToLoginUserResDto(userDetails.a));
    }

    @PostMapping("/validate")
    public Boolean validateToken(@RequestBody ValidateTokenReqDto token){
        return authService.validateToken(token.getToken());
    }
}
