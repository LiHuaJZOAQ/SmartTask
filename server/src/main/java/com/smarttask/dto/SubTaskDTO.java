package com.smarttask.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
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
}