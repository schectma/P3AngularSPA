package com.p3ngSPA.backend.exception;

public class InvalidAuctionEndTimeException extends RuntimeException{
    public InvalidAuctionEndTimeException(){
        super("Auction listing requires valid auction end time");
    }
}
