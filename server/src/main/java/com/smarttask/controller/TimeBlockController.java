package com.smarttask.controller;

import com.smarttask.dto.TimeBlockDTO;
import com.smarttask.service.TimeBlockService;
import com.smarttask.service.TokenService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/timeblocks")
public class TimeBlockController {
    
    private final TimeBlockService timeBlockService;
    private final TokenService tokenService;

    public TimeBlockController(TimeBlockService timeBlockService, TokenService tokenService) {
        this.timeBlockService = timeBlockService;
        this.tokenService = tokenService;
    }
    
    @PostMapping("/recurring")
    public ResponseEntity<TimeBlockDTO> createRecurring(
            @RequestParam Integer dayOfWeek,
            @RequestParam String startTime,
            @RequestParam String endTime,
            @CookieValue(name = "ACCESS_TOKEN", required = false) String accessToken) {
        Long userId = getUserId(accessToken);
        TimeBlockDTO block = timeBlockService.createRecurring(dayOfWeek, startTime, endTime, userId);
        return ResponseEntity.ok(block);
    }
    
    @PostMapping("/onetime")
    public ResponseEntity<TimeBlockDTO> createOneTime(
            @RequestParam LocalDate date,
            @RequestParam String startTime,
            @RequestParam String endTime,
            @CookieValue(name = "ACCESS_TOKEN", required = false) String accessToken) {
        Long userId = getUserId(accessToken);
        TimeBlockDTO block = timeBlockService.createOneTime(date, startTime, endTime, userId);
        return ResponseEntity.ok(block);
    }
    
    @GetMapping
    public ResponseEntity<List<TimeBlockDTO>> getAll(
            @CookieValue(name = "ACCESS_TOKEN", required = false) String accessToken) {
        Long userId = getUserId(accessToken);
        List<TimeBlockDTO> blocks = timeBlockService.getAll(userId);
        return ResponseEntity.ok(blocks);
    }
    
    @GetMapping("/weekly")
    public ResponseEntity<List<TimeBlockDTO>> getWeeklyOverview(
            @RequestParam LocalDate weekStart,
            @CookieValue(name = "ACCESS_TOKEN", required = false) String accessToken) {
        Long userId = getUserId(accessToken);
        List<TimeBlockDTO> blocks = timeBlockService.getWeeklyOverview(weekStart, userId);
        return ResponseEntity.ok(blocks);
    }
    
    @PutMapping("/{id}")
    public ResponseEntity<TimeBlockDTO> updateTimeBlock(
            @PathVariable Long id,
            @RequestParam String startTime,
            @RequestParam String endTime,
            @CookieValue(name = "ACCESS_TOKEN", required = false) String accessToken) {
        Long userId = getUserId(accessToken);
        TimeBlockDTO block = timeBlockService.updateTimeBlock(id, startTime, endTime, userId);
        return ResponseEntity.ok(block);
    }
    
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTimeBlock(
            @PathVariable Long id,
            @CookieValue(name = "ACCESS_TOKEN", required = false) String accessToken) {
        Long userId = getUserId(accessToken);
        timeBlockService.deleteTimeBlock(id, userId);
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