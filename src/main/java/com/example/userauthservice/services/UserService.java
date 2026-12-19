package com.example.userauthservice.services;

import com.example.userauthservice.dtos.UpdateProfileReqDto;
import com.example.userauthservice.exceptions.UnauthorizedException;
import com.example.userauthservice.exceptions.UserNotFoundException;
import com.example.userauthservice.models.Status;
import com.example.userauthservice.models.User;
import com.example.userauthservice.repos.UserRepo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Service
public class UserService implements IUserService {

    private final IAuthService authService;
    private final UserRepo userRepo;

    public UserService(IAuthService authService, UserRepo userRepo){
        this.authService = authService;
        this.userRepo = userRepo;
    }

    @Override
    public User getProfile(UUID userId) {

        return userRepo.findById(userId)
                .filter(user -> user.getStatus() == Status.ACTIVE)
                .orElseThrow(() ->
                        new UnauthorizedException("User not found or inactive")
                );
    }

    @Override
    @Transactional
    public User updateProfile(String userId, UpdateProfileReqDto reqDto) {
        User user = userRepo.findById(UUID.fromString(userId))
                .orElseThrow(() -> new UserNotFoundException("User not found"));

        if(reqDto.getFirstName() != null) user.setFirstName(reqDto.getFirstName());
        if(reqDto.getLastName() != null) user.setLastName(reqDto.getLastName());
        if(reqDto.getPhoneNumber() != null) user.setPhoneNumber(reqDto.getPhoneNumber());

        return userRepo.save(user);
    }

    @Override
    public User getUserDetailsBasedOnId(String id) {

        UUID uuidId = UUID.fromString(id);

        Optional<User> user = userRepo.findById(uuidId);
        if(user.isEmpty()) throw new UserNotFoundException("User Not Found!");

        return user.get();
    }
}
