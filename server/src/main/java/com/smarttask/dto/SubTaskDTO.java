package com.smarttask.dto;

import java.time.LocalDateTime;
import java.util.List;

public class SubTaskDTO {
    private Long id;
    private Long parentTaskId;
    private String title;
    private Integer estimatedDuration;
    private Integer priority;
    private String status;
    private List<Long> prerequisiteSubTaskIds;
    private List<Long> dependentSubTaskIds;
    private ScheduledSubTaskDTO scheduledAt;
    private LocalDateTime completedAt;

    public SubTaskDTO() {}

    public SubTaskDTO(Long id, Long parentTaskId, String title, Integer estimatedDuration,
                      Integer priority, String status, List<Long> prerequisiteSubTaskIds,
                      List<Long> dependentSubTaskIds, ScheduledSubTaskDTO scheduledAt,
                      LocalDateTime completedAt) {
        this.id = id;
        this.parentTaskId = parentTaskId;
        this.title = title;
        this.estimatedDuration = estimatedDuration;
        this.priority = priority;
        this.status = status;
        this.prerequisiteSubTaskIds = prerequisiteSubTaskIds;
        this.dependentSubTaskIds = dependentSubTaskIds;
        this.scheduledAt = scheduledAt;
        this.completedAt = completedAt;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getParentTaskId() { return parentTaskId; }
    public void setParentTaskId(Long parentTaskId) { this.parentTaskId = parentTaskId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public Integer getEstimatedDuration() { return estimatedDuration; }
    public void setEstimatedDuration(Integer estimatedDuration) { this.estimatedDuration = estimatedDuration; }
    public Integer getPriority() { return priority; }
    public void setPriority(Integer priority) { this.priority = priority; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public List<Long> getPrerequisiteSubTaskIds() { return prerequisiteSubTaskIds; }
    public void setPrerequisiteSubTaskIds(List<Long> prerequisiteSubTaskIds) { this.prerequisiteSubTaskIds = prerequisiteSubTaskIds; }
    public List<Long> getDependentSubTaskIds() { return dependentSubTaskIds; }
    public void setDependentSubTaskIds(List<Long> dependentSubTaskIds) { this.dependentSubTaskIds = dependentSubTaskIds; }
    public ScheduledSubTaskDTO getScheduledAt() { return scheduledAt; }
    public void setScheduledAt(ScheduledSubTaskDTO scheduledAt) { this.scheduledAt = scheduledAt; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
}
