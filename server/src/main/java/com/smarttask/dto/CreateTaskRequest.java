package com.smarttask.dto;

import jakarta.validation.constraints.*;
import lombok.Data;
import java.util.List;

@Data
public class CreateTaskRequest {
    @NotBlank(message = "Title is required")
    @Size(max = 200, message = "Title must be at most 200 characters")
    private String title;
    
    @Size(max = 2000, message = "Description must be at most 2000 characters")
    private String description;
    
    @NotNull(message = "Estimated duration is required")
    @Min(value = 1, message = "Estimated duration must be at least 1 minute")
    @Max(value = 1140, message = "Estimated duration must be at most 1140 minutes")
    private Integer estimatedDuration;
    
    @NotNull(message = "Priority is required")
    @Min(value = 1, message = "Priority must be between 1 and 5")
    @Max(value = 5, message = "Priority must be between 1 and 5")
    private Integer priority;
    
    @NotNull(message = "Sub-tasks are required")
    @Size(min = 1, message = "At least one sub-task is required")
    private List<SubTaskInput> subTasks;
    
    private List<SubTaskDependencyInput> dependencies;
}