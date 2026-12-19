package com.example.userauthservice.controllers;

import com.example.userauthservice.configs.SessionCookieFactory;
import com.example.userauthservice.dtos.UpdateProfileReqDto;
import com.example.userauthservice.dtos.UserDto;
import com.example.userauthservice.mappers.UserMapper;
import com.example.userauthservice.services.IUserService;
import com.example.userauthservice.services.SessionCache;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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
    public UserDto getProfile(
            @AuthenticationPrincipal SessionCache.Identity identity) {

        return userMapper.UserToUserProfileResDto(
                userService.getProfile(identity.userId())
        );
    }

    @PatchMapping("/me")
    public UserDto updateProfile(
            @CookieValue(name = SessionCookieFactory.COOKIE_NAME, required = false) String token,
            @RequestBody UpdateProfileReqDto reqDto){
        return userMapper.UserToUserProfileResDto(userService.updateProfile(token, reqDto));
    }

    @GetMapping("/{id}")
    public UserDto getUserDetailsBasedOnId(@PathVariable("id") String id){
        return userMapper.UserToUserProfileResDto(userService.getUserDetailsBasedOnId(id));
    }
}
