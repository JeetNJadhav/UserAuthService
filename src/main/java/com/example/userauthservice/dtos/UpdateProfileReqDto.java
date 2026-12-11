package com.example.userauthservice.dtos;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdateProfileReqDto {

    private String firstName;
    private String lastName;
    private String phoneNumber;
}
