package com.smarttask.dto;

import jakarta.validation.constraints.*;
import java.util.List;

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

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Integer getEstimatedDuration() { return estimatedDuration; }
    public void setEstimatedDuration(Integer estimatedDuration) { this.estimatedDuration = estimatedDuration; }
    public Integer getPriority() { return priority; }
    public void setPriority(Integer priority) { this.priority = priority; }
    public List<SubTaskInput> getSubTasks() { return subTasks; }
    public void setSubTasks(List<SubTaskInput> subTasks) { this.subTasks = subTasks; }
    public List<SubTaskDependencyInput> getDependencies() { return dependencies; }
    public void setDependencies(List<SubTaskDependencyInput> dependencies) { this.dependencies = dependencies; }
}
