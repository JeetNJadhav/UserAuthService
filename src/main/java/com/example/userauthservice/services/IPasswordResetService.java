package com.example.userauthservice.services;

public interface IPasswordResetService {
    void requestPasswordReset(String emailId);
    void resetPassword(String token, String newPassword);
}
