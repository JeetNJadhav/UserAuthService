package com.example.userauthservice.mappers;

import com.example.userauthservice.dtos.RegisterUserReqDto;
import com.example.userauthservice.dtos.RegisterUserResDto;
import com.example.userauthservice.models.User;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    public User RegisterUserReqDtoToUser(RegisterUserReqDto dto){
        User user = new User();
        user.setEmailId(dto.getEmailId());
        user.setFirstName(dto.getFirstName());
        user.setLastName(dto.getLastName());
        user.setPassword(dto.getPassword());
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
}
