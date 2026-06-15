package com.smarttask.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class SubTaskDependencyInput {
    @NotBlank(message = "Sub-task temp ID is required")
    @Size(max = 36, message = "Temp ID must be at most 36 characters")
    private String subTaskTempId;
    
    @NotBlank(message = "Prerequisite sub-task temp ID is required")
    @Size(max = 36, message = "Temp ID must be at most 36 characters")
    private String prereqSubTaskTempId;
}