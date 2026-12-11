package com.example.userauthservice.services;

import com.example.userauthservice.dtos.UpdateProfileReqDto;
import com.example.userauthservice.models.User;

public interface IUserService {
    User getProfile(String token);
    User updateProfile(String token, UpdateProfileReqDto reqDto);
}

