package com.smarttask.service;

import com.smarttask.dto.ScheduleResultDTO;
import com.smarttask.dto.ScheduledSubTaskDTO;
import com.smarttask.dto.TimeBlockDTO;
import com.smarttask.scheduler.TimeSlot;

import java.time.LocalDate;
import java.util.List;

public interface SchedulerService {
    ScheduleResultDTO generateSchedule(Long userId);
    ScheduleResultDTO rescheduleAfterCompletion(Long subTaskId, java.time.LocalDateTime completionTime, Long userId);
    ScheduleResultDTO rescheduleAfterTimeBlockChange(Long userId);
    List<ScheduledSubTaskDTO> getScheduledInRange(LocalDate start, LocalDate end, Long userId);
    List<String> getUnschedulableSubTaskNames(Long userId);
    List<TimeSlot> expandTimeBlocks(List<TimeBlockDTO> blocks, LocalDate from, LocalDate to);
}