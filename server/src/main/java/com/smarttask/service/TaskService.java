package com.smarttask.service;

import com.smarttask.dto.*;
import com.smarttask.entity.Task;

import java.util.List;

public interface TaskService {
    TaskDTO createTask(CreateTaskRequest request, Long userId);
    TaskDTO updateTask(Long id, UpdateTaskRequest request, Long userId);
    void deleteTask(Long id, Long userId);
    List<TaskDTO> getAllTasks(Long userId);
    TaskDTO getTaskById(Long id, Long userId);
}