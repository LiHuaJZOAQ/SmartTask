package com.smarttask.dto;

import java.time.LocalDate;
import java.time.LocalTime;

public class ScheduledSubTaskDTO {
    private Long id;
    private Long subTaskId;
    private String subTaskTitle;
    private Long parentTaskId;
    private String parentTaskTitle;
    private LocalDate scheduledDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private Integer duration;
    private Integer priority;
    private String status;
    private boolean hasUnmetPrerequisites;

    public ScheduledSubTaskDTO() {}

    public ScheduledSubTaskDTO(Long id, Long subTaskId, String subTaskTitle, Long parentTaskId,
                               String parentTaskTitle, LocalDate scheduledDate, LocalTime startTime,
                               LocalTime endTime, Integer duration, Integer priority,
                               String status, boolean hasUnmetPrerequisites) {
        this.id = id;
        this.subTaskId = subTaskId;
        this.subTaskTitle = subTaskTitle;
        this.parentTaskId = parentTaskId;
        this.parentTaskTitle = parentTaskTitle;
        this.scheduledDate = scheduledDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.duration = duration;
        this.priority = priority;
        this.status = status;
        this.hasUnmetPrerequisites = hasUnmetPrerequisites;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getSubTaskId() { return subTaskId; }
    public void setSubTaskId(Long subTaskId) { this.subTaskId = subTaskId; }
    public String getSubTaskTitle() { return subTaskTitle; }
    public void setSubTaskTitle(String subTaskTitle) { this.subTaskTitle = subTaskTitle; }
    public Long getParentTaskId() { return parentTaskId; }
    public void setParentTaskId(Long parentTaskId) { this.parentTaskId = parentTaskId; }
    public String getParentTaskTitle() { return parentTaskTitle; }
    public void setParentTaskTitle(String parentTaskTitle) { this.parentTaskTitle = parentTaskTitle; }
    public LocalDate getScheduledDate() { return scheduledDate; }
    public void setScheduledDate(LocalDate scheduledDate) { this.scheduledDate = scheduledDate; }
    public LocalTime getStartTime() { return startTime; }
    public void setStartTime(LocalTime startTime) { this.startTime = startTime; }
    public LocalTime getEndTime() { return endTime; }
    public void setEndTime(LocalTime endTime) { this.endTime = endTime; }
    public Integer getDuration() { return duration; }
    public void setDuration(Integer duration) { this.duration = duration; }
    public Integer getPriority() { return priority; }
    public void setPriority(Integer priority) { this.priority = priority; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public boolean isHasUnmetPrerequisites() { return hasUnmetPrerequisites; }
    public void setHasUnmetPrerequisites(boolean hasUnmetPrerequisites) { this.hasUnmetPrerequisites = hasUnmetPrerequisites; }
}
