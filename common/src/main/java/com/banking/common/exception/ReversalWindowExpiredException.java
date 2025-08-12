package com.banking.common.exception;

public class ReversalWindowExpiredException extends RuntimeException {
    public ReversalWindowExpiredException(String message) {
        super(message);
    }
}