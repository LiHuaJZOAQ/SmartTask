package com.smarttask.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class SubTaskDependencyInput {
    @NotBlank(message = "Sub-task temp ID is required")
    @Size(max = 36, message = "Temp ID must be at most 36 characters")
    private String subTaskTempId;

    @NotBlank(message = "Prerequisite sub-task temp ID is required")
    @Size(max = 36, message = "Temp ID must be at most 36 characters")
    private String prereqSubTaskTempId;

    public String getSubTaskTempId() { return subTaskTempId; }
    public void setSubTaskTempId(String subTaskTempId) { this.subTaskTempId = subTaskTempId; }
    public String getPrereqSubTaskTempId() { return prereqSubTaskTempId; }
    public void setPrereqSubTaskTempId(String prereqSubTaskTempId) { this.prereqSubTaskTempId = prereqSubTaskTempId; }
}
