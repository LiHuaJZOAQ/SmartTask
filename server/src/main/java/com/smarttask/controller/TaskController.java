package com.smarttask.controller;

import com.smarttask.dto.*;
import com.smarttask.service.TaskService;
import com.smarttask.service.SubTaskService;
import com.smarttask.security.JwtTokenProvider;
import com.smarttask.service.TokenService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {
    
    private final TaskService taskService;
    private final SubTaskService subTaskService;
    private final TokenService tokenService;
    private final JwtTokenProvider jwtTokenProvider;

    public TaskController(TaskService taskService, SubTaskService subTaskService,
                          TokenService tokenService, JwtTokenProvider jwtTokenProvider) {
        this.taskService = taskService;
        this.subTaskService = subTaskService;
        this.tokenService = tokenService;
        this.jwtTokenProvider = jwtTokenProvider;
    }
    
    @PostMapping
    public ResponseEntity<TaskDTO> createTask(
            @Valid @RequestBody CreateTaskRequest request,
            @CookieValue(name = "ACCESS_TOKEN", required = false) String accessToken) {
        Long userId = getUserId(accessToken);
        TaskDTO task = taskService.createTask(request, userId);
        return ResponseEntity.ok(task);
    }
    
    @GetMapping
    public ResponseEntity<List<TaskDTO>> getAllTasks(
            @CookieValue(name = "ACCESS_TOKEN", required = false) String accessToken) {
        Long userId = getUserId(accessToken);
        List<TaskDTO> tasks = taskService.getAllTasks(userId);
        return ResponseEntity.ok(tasks);
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<TaskDTO> getTaskById(
            @PathVariable Long id,
            @CookieValue(name = "ACCESS_TOKEN", required = false) String accessToken) {
        Long userId = getUserId(accessToken);
        TaskDTO task = taskService.getTaskById(id, userId);
        return ResponseEntity.ok(task);
    }
    
    @PutMapping("/{id}")
    public ResponseEntity<TaskDTO> updateTask(
            @PathVariable Long id,
            @Valid @RequestBody UpdateTaskRequest request,
            @CookieValue(name = "ACCESS_TOKEN", required = false) String accessToken) {
        Long userId = getUserId(accessToken);
        TaskDTO task = taskService.updateTask(id, request, userId);
        return ResponseEntity.ok(task);
    }
    
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTask(
            @PathVariable Long id,
            @CookieValue(name = "ACCESS_TOKEN", required = false) String accessToken) {
        Long userId = getUserId(accessToken);
        taskService.deleteTask(id, userId);
        return ResponseEntity.noContent().build();
    }
    
    @PostMapping("/{tid}/subtasks/{sid}/complete")
    public ResponseEntity<SubTaskDTO> markSubTaskCompleted(
            @PathVariable Long tid,
            @PathVariable Long sid,
            @RequestParam(required = false) String completionTime,
            @CookieValue(name = "ACCESS_TOKEN", required = false) String accessToken) {
        Long userId = getUserId(accessToken);
        LocalDateTime completion = completionTime != null ? 
                LocalDateTime.parse(completionTime) : null;
        SubTaskDTO subTask = subTaskService.markCompleted(sid, completion, userId);
        return ResponseEntity.ok(subTask);
    }
    
    @PostMapping("/{tid}/subtasks/{sid}/incomplete")
    public ResponseEntity<SubTaskDTO> markSubTaskIncomplete(
            @PathVariable Long tid,
            @PathVariable Long sid,
            @CookieValue(name = "ACCESS_TOKEN", required = false) String accessToken) {
        Long userId = getUserId(accessToken);
        SubTaskDTO subTask = subTaskService.markIncomplete(sid, userId);
        return ResponseEntity.ok(subTask);
    }
    
    @PostMapping("/subtasks/{sid}/dependencies/{prereqId}")
    public ResponseEntity<Void> addDependency(
            @PathVariable Long sid,
            @PathVariable Long prereqId,
            @CookieValue(name = "ACCESS_TOKEN", required = false) String accessToken) {
        Long userId = getUserId(accessToken);
        subTaskService.addDependency(sid, prereqId, userId);
        return ResponseEntity.ok().build();
    }
    
    @DeleteMapping("/subtasks/{sid}/dependencies/{prereqId}")
    public ResponseEntity<Void> removeDependency(
            @PathVariable Long sid,
            @PathVariable Long prereqId,
            @CookieValue(name = "ACCESS_TOKEN", required = false) String accessToken) {
        Long userId = getUserId(accessToken);
        subTaskService.removeDependency(sid, prereqId, userId);
        return ResponseEntity.noContent().build();
    }
    
    private Long getUserId(String accessToken) {
        if (accessToken == null || !tokenService.isTokenValid(accessToken)) {
            throw new org.springframework.security.access.AccessDeniedException("Unauthorized");
        }
        Optional<Long> userIdOpt = tokenService.getUserIdFromToken(accessToken);
        return userIdOpt.orElseThrow(() -> new org.springframework.security.access.AccessDeniedException("Unauthorized"));
    }
}