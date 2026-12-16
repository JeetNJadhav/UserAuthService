package com.example.userauthservice.mappers;

import com.example.userauthservice.dtos.LoginUserResDto;
import com.example.userauthservice.dtos.RegisterUserReqDto;
import com.example.userauthservice.dtos.RegisterUserResDto;
import com.example.userauthservice.dtos.UserDto;
import com.example.userauthservice.models.Role;
import com.example.userauthservice.models.User;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.Set;

@Component
public class UserMapper {

    public User RegisterUserReqDtoToUser(RegisterUserReqDto dto){
        User user = new User();
        user.setEmailId(dto.getEmailId());
        user.setFirstName(dto.getFirstName());
        user.setLastName(dto.getLastName());
        user.setPhoneNumber(dto.getPhoneNumber());
        return user;
    }

    public RegisterUserResDto UserToRegisterUserResDto(User user){
        RegisterUserResDto dto = new RegisterUserResDto();
        dto.setEmailId(user.getEmailId());
        dto.setFirstName(user.getFirstName());
        dto.setLastName(user.getLastName());
        dto.setPhoneNumber(user.getPhoneNumber());
        return dto;
    }

    public LoginUserResDto UserToLoginUserResDto(User user){
        LoginUserResDto dto = new LoginUserResDto();
        dto.setEmailId(user.getEmailId());
        dto.setFirstName(user.getFirstName());
        dto.setLastName(user.getLastName());
        dto.setPhoneNumber(user.getPhoneNumber());
        return dto;
    }

    public UserDto UserToUserProfileResDto(User user){
        UserDto dto = new UserDto();
        dto.setId(user.getId().toString());
        dto.setEmailId(user.getEmailId());
        dto.setFirstName(user.getFirstName());
        dto.setLastName(user.getLastName());
        dto.setPhoneNumber(user.getPhoneNumber());

        Set<String> roles = new HashSet<>();
        for(Role role: user.getRoleList()){
            roles.add(role.getValue());
        }

        dto.setRoles(roles);

        return dto;
    }
}
