package com.smarttask.exception;

public class WeakPasswordException extends RuntimeException {
    private final String code = "WEAK_PASSWORD";
    
    public WeakPasswordException(String message) {
        super(message);
    }
    
    public String getCode() {
        return code;
    }
}