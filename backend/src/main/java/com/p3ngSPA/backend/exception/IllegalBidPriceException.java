package com.p3ngSPA.backend.exception;

public class IllegalBidPriceException extends RuntimeException{
    public IllegalBidPriceException(Double currentPrice){
        super("Bid price must be higher than current price (" + currentPrice + ")");
    }
}
