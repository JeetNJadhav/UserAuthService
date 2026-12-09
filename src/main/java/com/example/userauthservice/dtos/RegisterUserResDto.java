package com.example.userauthservice.dtos;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RegisterUserResDto {
    private String firstName;
    private String LastName;
    private String emailId;
    private String phoneNumber;
}
