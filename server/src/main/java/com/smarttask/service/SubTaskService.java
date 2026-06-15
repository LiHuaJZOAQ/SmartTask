package com.smarttask.service;

import com.smarttask.dto.SubTaskDTO;
import java.time.LocalDateTime;

public interface SubTaskService {
    SubTaskDTO getById(Long id, Long userId);
    SubTaskDTO markCompleted(Long id, LocalDateTime completionTime, Long userId);
    SubTaskDTO markIncomplete(Long id, Long userId);
    void addDependency(Long subTaskId, Long prereqId, Long userId);
    void removeDependency(Long subTaskId, Long prereqId, Long userId);
}