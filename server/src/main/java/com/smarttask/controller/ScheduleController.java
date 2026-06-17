package com.smarttask.controller;

import com.smarttask.dto.ScheduleResultDTO;
import com.smarttask.dto.ScheduledSubTaskDTO;
import com.smarttask.service.SchedulerService;
import com.smarttask.service.TokenService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/schedule")
public class ScheduleController {
    
    private final SchedulerService schedulerService;
    private final TokenService tokenService;

    public ScheduleController(SchedulerService schedulerService, TokenService tokenService) {
        this.schedulerService = schedulerService;
        this.tokenService = tokenService;
    }
    
    @PostMapping("/generate")
    public ResponseEntity<ScheduleResultDTO> generateSchedule(
            @CookieValue(name = "ACCESS_TOKEN", required = false) String accessToken) {
        Long userId = getUserId(accessToken);
        ScheduleResultDTO result = schedulerService.generateSchedule(userId);
        return ResponseEntity.ok(result);
    }
    
    @GetMapping
    public ResponseEntity<List<ScheduledSubTaskDTO>> getScheduledInRange(
            @RequestParam LocalDate start,
            @RequestParam LocalDate end,
            @CookieValue(name = "ACCESS_TOKEN", required = false) String accessToken) {
        Long userId = getUserId(accessToken);
        List<ScheduledSubTaskDTO> scheduled = schedulerService.getScheduledInRange(start, end, userId);
        return ResponseEntity.ok(scheduled);
    }
    
    @GetMapping("/unschedulable")
    public ResponseEntity<List<String>> getUnschedulable(
            @CookieValue(name = "ACCESS_TOKEN", required = false) String accessToken) {
        Long userId = getUserId(accessToken);
        List<String> unschedulable = schedulerService.getUnschedulableSubTaskNames(userId);
        return ResponseEntity.ok(unschedulable);
    }
    
    private Long getUserId(String accessToken) {
        if (accessToken == null || !tokenService.isTokenValid(accessToken)) {
            throw new org.springframework.security.access.AccessDeniedException("Unauthorized");
        }
        Optional<Long> userIdOpt = tokenService.getUserIdFromToken(accessToken);
        return userIdOpt.orElseThrow(() -> new org.springframework.security.access.AccessDeniedException("Unauthorized"));
    }
}