package com.example.userauthservice.exceptions;

public class EmailAlreadyInUseException extends RuntimeException{
    public EmailAlreadyInUseException (String message){
        super(message);
    }
}
