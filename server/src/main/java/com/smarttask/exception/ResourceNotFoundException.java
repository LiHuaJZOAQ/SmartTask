package com.smarttask.exception;

public class ResourceNotFoundException extends RuntimeException {
    private final String code = "RESOURCE_NOT_FOUND";
    
    public ResourceNotFoundException(String message) {
        super(message);
    }
    
    public String getCode() {
        return code;
    }
}