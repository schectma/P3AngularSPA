package com.p3ngSPA.backend.exception;

public class NotEnoughStockException extends RuntimeException{
    public NotEnoughStockException(int stockQuantity){
        super("Not enough in stock. Current stock quantity: " + stockQuantity);
    }
}
