package com.p3ngSPA.backend.exception;

public class ProductNotFoundException extends RuntimeException{
    public ProductNotFoundException(Long id){
        super("No Product found with ID: " + id);
    }
}
