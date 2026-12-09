package com.example.userauthservice.dtos;

import jakarta.persistence.Column;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class LoginUserReqDto {

    @NotBlank(message = "Email is Required")
    @Email(message = "Invalid email format")
    private String emailId;

    @NotBlank(message = "Password is Required")
    private String password;
}
