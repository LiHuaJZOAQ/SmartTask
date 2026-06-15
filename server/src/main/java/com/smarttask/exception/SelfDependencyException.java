package com.smarttask.exception;

public class SelfDependencyException extends RuntimeException {
    private final String code = "SELF_DEPENDENCY";
    
    public SelfDependencyException(String message) {
        super(message);
    }
    
    public String getCode() {
        return code;
    }
}