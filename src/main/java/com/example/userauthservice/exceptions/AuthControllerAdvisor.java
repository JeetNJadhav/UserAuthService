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
    public ResponseEntity<?> handleEmailInUse(EmailAlreadyInUseException e){
        Map<String, Object> map = new HashMap<>();
        map.put("status", 409);
        map.put("message", e.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(map);
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<?> handleUserNotFound(InvalidCredentialsException e){
        Map<String, Object> map = new HashMap<>();
        map.put("status", HttpStatus.UNAUTHORIZED.value());
        map.put("message", e.getMessage());
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(map);
    }
}
