package com.smarttask.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class SubTaskInput {
    @NotBlank(message = "Title is required")
    @Size(max = 200, message = "Title must be at most 200 characters")
    private String title;
    
    @NotNull(message = "Estimated duration is required")
    @Min(value = 1, message = "Estimated duration must be at least 1 minute")
    @Max(value = 1140, message = "Estimated duration must be at most 1140 minutes")
    private Integer estimatedDuration;
    
    @Min(value = 1, message = "Priority must be between 1 and 5")
    @Max(value = 5, message = "Priority must be between 1 and 5")
    private Integer priority;
    
    @NotBlank(message = "Temp ID is required")
    @Size(max = 36, message = "Temp ID must be at most 36 characters")
    private String tempId;
}