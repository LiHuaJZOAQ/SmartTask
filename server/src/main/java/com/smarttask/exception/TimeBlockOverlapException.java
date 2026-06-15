package com.smarttask.exception;

public class TimeBlockOverlapException extends RuntimeException {
    private final String code = "TIME_BLOCK_OVERLAP";
    
    public TimeBlockOverlapException(String message) {
        super(message);
    }
    
    public String getCode() {
        return code;
    }
}