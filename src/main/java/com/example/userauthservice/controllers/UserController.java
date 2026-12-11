package com.example.userauthservice.controllers;

import com.example.userauthservice.configs.SessionCookieFactory;
import com.example.userauthservice.dtos.UpdateProfileReqDto;
import com.example.userauthservice.dtos.UserProfileResDto;
import com.example.userauthservice.mappers.UserMapper;
import com.example.userauthservice.services.IUserService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/users")
public class UserController {

    private final IUserService userService;
    private final UserMapper userMapper;

    public UserController(IUserService userService, UserMapper userMapper){
        this.userService = userService;
        this.userMapper = userMapper;
    }

    @GetMapping("/me")
    public UserProfileResDto getProfile(
            @CookieValue(name = SessionCookieFactory.COOKIE_NAME, required = false) String token){
        return userMapper.UserToUserProfileResDto(userService.getProfile(token));
    }

    @PatchMapping("/me")
    public UserProfileResDto updateProfile(
            @CookieValue(name = SessionCookieFactory.COOKIE_NAME, required = false) String token,
            @RequestBody UpdateProfileReqDto reqDto){
        return userMapper.UserToUserProfileResDto(userService.updateProfile(token, reqDto));
    }
}
