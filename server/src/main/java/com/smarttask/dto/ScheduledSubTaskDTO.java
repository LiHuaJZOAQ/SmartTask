package com.smarttask.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;
import java.time.LocalTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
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
}