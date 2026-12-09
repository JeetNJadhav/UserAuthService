package com.example.userauthservice.services;

import com.example.userauthservice.dtos.RegisterUserReqDto;
import com.example.userauthservice.exceptions.EmailAlreadyInUseException;
import com.example.userauthservice.models.Role;
import com.example.userauthservice.models.User;
import com.example.userauthservice.repos.RoleRepo;
import com.example.userauthservice.repos.UserRepo;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class AuthService implements IAuthService{

    private UserRepo userRepo;
    private RoleRepo roleRepo;
    private PasswordEncoder passwordEncoder;

    public AuthService(UserRepo userRepo, PasswordEncoder passwordEncoder,
                       RoleRepo roleRepo){
        this.userRepo = userRepo;
        this.passwordEncoder = passwordEncoder;
        this.roleRepo = roleRepo;
    }

    public User registerUser(RegisterUserReqDto reqDto){
        Optional<User> userDb = userRepo.findByEmailId(reqDto.getEmailId());
        if(userDb.isPresent()) throw new EmailAlreadyInUseException("Email Already In Use!");

        User user = new User();
        user.setEmailId(reqDto.getEmailId());
        user.setFirstName(reqDto.getFirstName());
        user.setLastName(reqDto.getLastName());
        user.setPassword(passwordEncoder.encode(reqDto.getPassword()));
        user.setPhoneNumber(reqDto.getPhoneNumber());

        Set<Role> roleList = new HashSet<>();
        Optional<Role> role = roleRepo.findByValue("ROLE_USER");
        if(role.isEmpty()){
            Role newRole = new Role();
            newRole.setValue("ROLE_USER");
            roleList.add(roleRepo.save(newRole));
        } else {
            roleList.add(role.get());
        }

        user.setRoleList(roleList);
        return userRepo.save(user);
    }
}
