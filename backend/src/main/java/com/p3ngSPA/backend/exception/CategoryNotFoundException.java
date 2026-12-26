package com.p3ngSPA.backend.exception;

public class CategoryNotFoundException extends RuntimeException{
    public CategoryNotFoundException(Long id){
        super("No Category found with ID: " + id);
    }
}
