package com.example.userauthservice.services;

import com.example.userauthservice.dtos.UpdateProfileReqDto;
import com.example.userauthservice.models.User;

import java.util.UUID;

public interface IUserService {
    User updateProfile(String userId, UpdateProfileReqDto request);
    User getUserDetailsBasedOnId(String id);
    User getProfile(UUID userId);
}

