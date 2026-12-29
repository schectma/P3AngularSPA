package com.p3ngSPA.backend.exception;

public class UserNotFoundException extends RuntimeException{
    public UserNotFoundException(Long id){
        super("No User found with ID: " + id);
    }
}
