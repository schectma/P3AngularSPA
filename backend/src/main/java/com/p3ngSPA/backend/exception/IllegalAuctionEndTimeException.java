package com.p3ngSPA.backend.exception;

public class IllegalAuctionEndTimeException extends RuntimeException{
    public IllegalAuctionEndTimeException(){
        super("Fixed-price listing cannont set auction end time");
    }
}
