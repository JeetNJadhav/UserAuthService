package com.example.userauthservice.services;

import com.example.userauthservice.dtos.LoginUserReqDto;
import com.example.userauthservice.dtos.LoginUserResDto;
import com.example.userauthservice.dtos.RegisterUserReqDto;
import com.example.userauthservice.exceptions.EmailAlreadyInUseException;
import com.example.userauthservice.exceptions.InvalidCredentialsException;
import com.example.userauthservice.mappers.UserMapper;
import com.example.userauthservice.models.Role;
import com.example.userauthservice.models.User;
import com.example.userauthservice.repos.RoleRepo;
import com.example.userauthservice.repos.UserRepo;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class AuthService implements IAuthService{

    private final UserRepo userRepo;
    private final RoleRepo roleRepo;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;

    public AuthService(UserRepo userRepo, PasswordEncoder passwordEncoder,
                       RoleRepo roleRepo, UserMapper userMapper){
        this.userRepo = userRepo;
        this.passwordEncoder = passwordEncoder;
        this.roleRepo = roleRepo;
        this.userMapper = userMapper;
    }

    @Transactional
    public User registerUser(RegisterUserReqDto reqDto){
        Optional<User> userDb = userRepo.findByEmailId(reqDto.getEmailId());
        if(userDb.isPresent()) throw new EmailAlreadyInUseException("Email Already In Use!");

        User user = userMapper.RegisterUserReqDtoToUser(reqDto);
        user.setPassword(passwordEncoder.encode(reqDto.getPassword()));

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

    @Override
    public User loginUser(LoginUserReqDto reqDto) {
        Optional<User> userDb = userRepo.findByEmailId(reqDto.getEmailId());

        if(userDb.isEmpty()) throw new InvalidCredentialsException("Invalid email or password");

        if(!passwordEncoder.matches(reqDto.getPassword(), userDb.get().getPassword()))
            throw new InvalidCredentialsException("Invalid email or password");

        return userDb.get();
    }
}
