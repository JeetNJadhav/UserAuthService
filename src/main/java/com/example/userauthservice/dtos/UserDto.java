package com.example.userauthservice.dtos;

import lombok.Getter;
import lombok.Setter;

import java.util.Set;

@Getter
@Setter
public class UserDto {
    private String id;
    private String firstName;
    private String lastName;
    private String emailId;
    private String phoneNumber;
    private Set<String> roles;
}
