package com.smarttask.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class UpdateTaskRequest {
    @Size(max = 200, message = "Title must be at most 200 characters")
    private String title;
    
    @Size(max = 2000, message = "Description must be at most 2000 characters")
    private String description;
    
    @Min(value = 1, message = "Estimated duration must be at least 1 minute")
    @Max(value = 1140, message = "Estimated duration must be at most 1140 minutes")
    private Integer estimatedDuration;
    
    @Min(value = 1, message = "Priority must be between 1 and 5")
    @Max(value = 5, message = "Priority must be between 1 and 5")
    private Integer priority;
}