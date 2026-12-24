package com.example.userauthservice.services;

import com.example.userauthservice.events.UserEvent;
import org.springframework.context.ApplicationEventPublisher;
import com.example.userauthservice.exceptions.UnauthorizedException;
import com.example.userauthservice.models.Status;
import com.example.userauthservice.dtos.RegisterUserReqDto;
import com.example.userauthservice.dtos.SocialUserDetails;
import com.example.userauthservice.exceptions.EmailAlreadyInUseException;
import com.example.userauthservice.mappers.UserMapper;
import com.example.userauthservice.models.AuthProvider;
import com.example.userauthservice.models.Role;
import com.example.userauthservice.models.SocialIdentity;
import com.example.userauthservice.models.User;
import com.example.userauthservice.repos.RoleRepo;
import com.example.userauthservice.repos.SocialIdentityRepo;
import com.example.userauthservice.repos.UserRepo;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RegistrationService implements IRegistrationService{

    private final UserRepo userRepo;
    private final RoleRepo roleRepo;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;
    private final SocialIdentityRepo socialIdentityRepo;
    private final ApplicationEventPublisher events;

    @Override
    @Transactional
    public User registerUser(RegisterUserReqDto reqDto) {

        if (userRepo.findByEmailId(reqDto.getEmailId()).isPresent()) {
            throw new EmailAlreadyInUseException("Email Already In Use!");
        }

        User user = userMapper.RegisterUserReqDtoToUser(reqDto);

        user.setPassword(
                passwordEncoder.encode(reqDto.getPassword())
        );

        return saveNewUser(user);
    }

    private User saveNewUser(User user) {

        Set<Role> roleList = new HashSet<>();

        Optional<Role> role = roleRepo.findByValue("ROLE_USER");

        if (role.isEmpty()) {
            Role newRole = new Role();
            newRole.setValue("ROLE_USER");

            roleList.add(roleRepo.save(newRole));
        } else {
            roleList.add(role.get());
        }

        user.setRoleList(roleList);

        User saved = userRepo.save(user);
        events.publishEvent(UserEvent.registered(saved.getId(), saved.getEmailId()));
        return saved;
    }

    @Override
    @Transactional
    public User findOrRegisterSocialUser(SocialUserDetails details) {

        Optional<SocialIdentity> identity =
                socialIdentityRepo.findByProviderAndIssuerAndProviderUserId(
                        details.provider(),
                        details.issuer(),
                        details.providerUserId()
                );

        if (identity.isPresent()) {
            SocialIdentity linked = identity.get();
            if (linked.getStatus() != Status.ACTIVE) {
                throw new UnauthorizedException("Social login is disabled");
            }
            return linked.getUser();
        }

        Optional<User> existingUser = Optional.empty();

        // Preserve existing Google accounts during migration
        if(details.provider() == AuthProvider.GOOGLE) {

            existingUser = userRepo.findByGoogleSubject(
                    details.providerUserId()
            );
        }

        User user;

        if(existingUser.isPresent()) {

            user = existingUser.get();

        } else {

            if(userRepo.findByEmailId(details.email()).isPresent()) {

                throw new EmailAlreadyInUseException(
                        "Use the original login method"
                );
            }

            User fresh = new User();

            fresh.setEmailId(details.email());
            fresh.setFirstName(details.firstName());
            fresh.setLastName(details.lastName());

            fresh.setPassword(passwordEncoder.encode(
                    UUID.randomUUID().toString()
            ));

            user = saveNewUser(fresh);
        }

        SocialIdentity socialIdentity = new SocialIdentity();

        socialIdentity.setProvider(details.provider());
        socialIdentity.setIssuer(details.issuer());
        socialIdentity.setProviderUserId(details.providerUserId());
        socialIdentity.setUser(user);

        socialIdentityRepo.save(socialIdentity);

        return user;
    }
}