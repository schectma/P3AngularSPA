package com.p3ngSPA.backend.exception;

public class ReviewerMismatchException extends RuntimeException{
    public ReviewerMismatchException(){
        super("Review does not belong to the user");
    }
}
