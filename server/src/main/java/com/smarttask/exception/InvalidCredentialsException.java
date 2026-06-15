package com.smarttask.exception;

public class InvalidCredentialsException extends RuntimeException {
    private final String code = "INVALID_CREDENTIALS";
    
    public InvalidCredentialsException(String message) {
        super(message);
    }
    
    public String getCode() {
        return code;
    }
}