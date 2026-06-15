package com.smarttask.exception;

public class CircularDependencyException extends RuntimeException {
    private final String code = "CIRCULAR_DEPENDENCY";
    
    public CircularDependencyException(String message) {
        super(message);
    }
    
    public String getCode() {
        return code;
    }
}