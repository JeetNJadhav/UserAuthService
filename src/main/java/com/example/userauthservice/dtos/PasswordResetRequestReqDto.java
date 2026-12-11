package com.example.userauthservice.dtos;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PasswordResetRequestReqDto {

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    private String emailId;
}
