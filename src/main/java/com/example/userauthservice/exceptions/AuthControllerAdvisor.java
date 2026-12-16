package com.example.userauthservice.exceptions;


import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class AuthControllerAdvisor {

    @ExceptionHandler(EmailAlreadyInUseException.class)
    public ResponseEntity<Map<String, Object>> handleEmailInUse(
            EmailAlreadyInUseException e) {
        return buildResponse(HttpStatus.CONFLICT, e);
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidCredentials(
            InvalidCredentialsException e) {
        return buildResponse(HttpStatus.UNAUTHORIZED, e);
    }

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleUserNotFound(
            UserNotFoundException e) {
        return buildResponse(HttpStatus.NOT_FOUND, e);
    }

    @ExceptionHandler(InvalidResetTokenException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidResetToken(
            InvalidResetTokenException e) {
        return buildResponse(HttpStatus.BAD_REQUEST, e);
    }

    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<Map<String, Object>> handleUnauthorized(
            UnauthorizedException e) {
        return buildResponse(HttpStatus.UNAUTHORIZED, e);
    }

    private ResponseEntity<Map<String, Object>> buildResponse(
            HttpStatus status, Exception e) {

        Map<String, Object> map = new HashMap<>();
        map.put("status", status.value());
        map.put("message", e.getMessage());

        return ResponseEntity.status(status).body(map);
    }
}
