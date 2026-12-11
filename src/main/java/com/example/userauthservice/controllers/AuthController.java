package com.example.userauthservice.controllers;

import com.example.userauthservice.configs.SessionCookieFactory;
import com.example.userauthservice.configs.SessionProperties;
import com.example.userauthservice.dtos.*;
import com.example.userauthservice.mappers.UserMapper;
import com.example.userauthservice.models.User;
import com.example.userauthservice.services.AuthService;
import com.example.userauthservice.services.IPasswordResetService;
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
    private final IPasswordResetService passwordResetService;

    public AuthController(
            AuthService authService,
            UserMapper userMapper,
            SessionProperties sessionProperties,
            SessionCookieFactory sessionCookieFactory,
            IPasswordResetService passwordResetService
    ){
        this.authService = authService;
        this.userMapper = userMapper;
        this.sessionProperties = sessionProperties;
        this.sessionCookieFactory = sessionCookieFactory;
        this.passwordResetService = passwordResetService;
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

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@CookieValue(name = SessionCookieFactory.COOKIE_NAME) String token){
        authService.logout(token);
        HttpHeaders headers = new HttpHeaders();
        System.out.println("Factory-----> "+sessionCookieFactory.clear());
        headers.add(HttpHeaders.SET_COOKIE, sessionCookieFactory.clear().toString());
        return ResponseEntity.status(HttpStatus.NO_CONTENT).headers(headers).build();
    }

    @PostMapping("/password-reset/request")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void requestPasswordReset(@Valid @RequestBody PasswordResetRequestReqDto reqDto){
        passwordResetService.requestPasswordReset(reqDto.getEmailId());
    }

    @PostMapping("/password-reset/confirm")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(@Valid @RequestBody PasswordResetConfirmReqDto reqDto){
        passwordResetService.resetPassword(reqDto.getToken(), reqDto.getNewPassword());
    }
}
