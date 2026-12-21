package com.example.userauthservice.services;

import com.example.userauthservice.dtos.RegisterUserReqDto;
import com.example.userauthservice.dtos.SocialUserDetails;
import com.example.userauthservice.models.User;

public interface IRegistrationService {

    User registerUser(RegisterUserReqDto request);

    User findOrRegisterSocialUser(SocialUserDetails details);
}