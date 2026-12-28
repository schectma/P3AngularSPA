package com.p3ngSPA.backend.exception;

public class UserNotMatchSellerException extends RuntimeException{
    public UserNotMatchSellerException(){
        super("User does not match the owner of the listing");
    }
}
