package com.p3ngSPA.backend.exception;

public class ListingNotFoundException extends RuntimeException{
    public ListingNotFoundException(Long id){
        super("No Listing found with ID: " + id);
    }
}
