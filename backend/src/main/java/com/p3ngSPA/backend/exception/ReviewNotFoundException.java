package com.p3ngSPA.backend.exception;

public class ReviewNotFoundException extends RuntimeException{
    public ReviewNotFoundException(Long id){
        super("No review found with ID: " + id);
    }
}
