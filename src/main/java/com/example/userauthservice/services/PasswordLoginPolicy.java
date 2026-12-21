package com.example.userauthservice.services;

import com.example.userauthservice.models.Status;
import com.example.userauthservice.models.User;
import com.example.userauthservice.repos.SocialIdentityRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PasswordLoginPolicy {
    private final SocialIdentityRepo socialIdentityRepo;

    public boolean isAllowed(User user) {
        return user.getStatus() == Status.ACTIVE
                && user.getGoogleSubject() == null
                && !socialIdentityRepo.existsByUser(user);
    }
}
