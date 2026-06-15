package com.smarttask.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ScheduleResultDTO {
    private List<ScheduledSubTaskDTO> scheduled;
    private List<String> unschedulableNames;
    private boolean rescheduled;
    private String notificationMessage;
}