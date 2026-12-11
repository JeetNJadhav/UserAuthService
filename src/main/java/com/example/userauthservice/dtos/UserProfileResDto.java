package com.example.userauthservice.dtos;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UserProfileResDto {
    private String firstName;
    private String lastName;
    private String emailId;
    private String phoneNumber;
}
