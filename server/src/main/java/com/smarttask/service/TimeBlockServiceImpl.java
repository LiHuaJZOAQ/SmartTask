package com.smarttask.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smarttask.dto.TimeBlockDTO;
import com.smarttask.entity.ScheduledSubTask;
import com.smarttask.entity.TimeBlock;
import com.smarttask.exception.ResourceNotFoundException;
import com.smarttask.exception.TimeBlockOverlapException;
import com.smarttask.mapper.ScheduledSubTaskMapper;
import com.smarttask.mapper.TimeBlockMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class TimeBlockServiceImpl implements TimeBlockService {
    
    private final TimeBlockMapper timeBlockMapper;
    private final ScheduledSubTaskMapper scheduledSubTaskMapper;

    public TimeBlockServiceImpl(TimeBlockMapper timeBlockMapper, ScheduledSubTaskMapper scheduledSubTaskMapper) {
        this.timeBlockMapper = timeBlockMapper;
        this.scheduledSubTaskMapper = scheduledSubTaskMapper;
    }
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public TimeBlockDTO createRecurring(Integer dayOfWeek, String startTime, String endTime, Long userId) {
        LocalTime start = LocalTime.parse(startTime, TIME_FORMAT);
        LocalTime end = LocalTime.parse(endTime, TIME_FORMAT);
        
        // Validate duration (15-1440 minutes)
        long duration = java.time.Duration.between(start, end).toMinutes();
        if (duration < 15 || duration > 1440) {
            throw new IllegalArgumentException("Time block duration must be between 15 and 1440 minutes");
        }
        
        // Validate no overlap with existing recurring blocks
        validateNoOverlap(null, "recurring", dayOfWeek, null, start, end, userId);
        
        TimeBlock block = new TimeBlock();
        block.setUserId(userId);
        block.setType("recurring");
        block.setDayOfWeek(dayOfWeek);
        block.setStartTime(start);
        block.setEndTime(end);
        
        timeBlockMapper.insert(block);
        
        return toDTO(block);
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public TimeBlockDTO createOneTime(LocalDate date, String startTime, String endTime, Long userId) {
        LocalTime start = LocalTime.parse(startTime, TIME_FORMAT);
        LocalTime end = LocalTime.parse(endTime, TIME_FORMAT);
        
        // Validate duration (15-1440 minutes)
        long duration = java.time.Duration.between(start, end).toMinutes();
        if (duration < 15 || duration > 1440) {
            throw new IllegalArgumentException("Time block duration must be between 15 and 1440 minutes");
        }
        
        // Validate no overlap
        validateNoOverlap(null, "one-time", null, date, start, end, userId);
        
        TimeBlock block = new TimeBlock();
        block.setUserId(userId);
        block.setType("one-time");
        block.setDate(date);
        block.setStartTime(start);
        block.setEndTime(end);
        
        timeBlockMapper.insert(block);
        
        return toDTO(block);
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public TimeBlockDTO updateTimeBlock(Long id, String startTime, String endTime, Long userId) {
        TimeBlock block = timeBlockMapper.selectOne(new LambdaQueryWrapper<TimeBlock>()
                .eq(TimeBlock::getId, id)
                .eq(TimeBlock::getUserId, userId));
        
        if (block == null) {
            throw new ResourceNotFoundException("Time block not found");
        }
        
        LocalTime start = LocalTime.parse(startTime, TIME_FORMAT);
        LocalTime end = LocalTime.parse(endTime, TIME_FORMAT);
        
        // Validate duration
        long duration = java.time.Duration.between(start, end).toMinutes();
        if (duration < 15 || duration > 1440) {
            throw new IllegalArgumentException("Time block duration must be between 15 and 1440 minutes");
        }
        
        // Validate no overlap (excluding current block)
        validateNoOverlap(id, block.getType(), block.getDayOfWeek(), block.getDate(), start, end, userId);
        
        block.setStartTime(start);
        block.setEndTime(end);
        
        timeBlockMapper.updateById(block);
        
        return toDTO(block);
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteTimeBlock(Long id, Long userId) {
        TimeBlock block = timeBlockMapper.selectOne(new LambdaQueryWrapper<TimeBlock>()
                .eq(TimeBlock::getId, id)
                .eq(TimeBlock::getUserId, userId));
        
        if (block == null) {
            throw new ResourceNotFoundException("Time block not found");
        }
        
        // Reschedule affected sub-tasks (set to pending)
        // This is handled by the scheduler when needed
        
        timeBlockMapper.deleteById(id);
    }
    
    @Override
    public List<TimeBlockDTO> getAll(Long userId) {
        List<TimeBlock> blocks = timeBlockMapper.selectList(new LambdaQueryWrapper<TimeBlock>()
                .eq(TimeBlock::getUserId, userId)
                .orderByAsc(TimeBlock::getDayOfWeek)
                .orderByAsc(TimeBlock::getDate)
                .orderByAsc(TimeBlock::getStartTime));
        
        return blocks.stream().map(this::toDTO).collect(Collectors.toList());
    }
    
    @Override
    public List<TimeBlockDTO> getWeeklyOverview(LocalDate weekStart, Long userId) {
        // Get all recurring blocks
        List<TimeBlock> recurringBlocks = timeBlockMapper.selectList(new LambdaQueryWrapper<TimeBlock>()
                .eq(TimeBlock::getUserId, userId)
                .eq(TimeBlock::getType, "recurring"));
        
        // Get one-time blocks for this week
        LocalDate weekEnd = weekStart.plusDays(6);
        List<TimeBlock> oneTimeBlocks = timeBlockMapper.selectList(new LambdaQueryWrapper<TimeBlock>()
                .eq(TimeBlock::getUserId, userId)
                .eq(TimeBlock::getType, "one-time")
                .ge(TimeBlock::getDate, weekStart)
                .le(TimeBlock::getDate, weekEnd));
        
        List<TimeBlockDTO> result = new ArrayList<>();
        
        // Expand recurring blocks to the week
        for (TimeBlock block : recurringBlocks) {
            LocalDate current = weekStart;
            while (!current.isAfter(weekEnd)) {
                if (current.getDayOfWeek().getValue() == block.getDayOfWeek()) {
                    TimeBlockDTO dto = new TimeBlockDTO();
                    dto.setId(block.getId());
                    dto.setType(block.getType());
                    dto.setDayOfWeek(block.getDayOfWeek());
                    dto.setDate(current);
                    dto.setStartTime(block.getStartTime());
                    dto.setEndTime(block.getEndTime());
                    dto.setDuration((int) java.time.Duration.between(block.getStartTime(), block.getEndTime()).toMinutes());
                    result.add(dto);
                }
                current = current.plusDays(1);
            }
        }
        
        // Add one-time blocks
        result.addAll(oneTimeBlocks.stream().map(this::toDTO).collect(Collectors.toList()));
        
        // Sort by date and start time
        result.sort(Comparator.comparing(TimeBlockDTO::getDate)
                .thenComparing(TimeBlockDTO::getStartTime));
        
        return result;
    }
    
    private void validateNoOverlap(Long id, String type, Integer dayOfWeek, LocalDate date, 
            LocalTime start, LocalTime end, Long userId) {
        
        // Get all existing blocks
        List<TimeBlock> existingBlocks = timeBlockMapper.selectList(new LambdaQueryWrapper<TimeBlock>()
                .eq(TimeBlock::getUserId, userId));
        
        // Filter out the block being edited
        if (id != null) {
            existingBlocks = new ArrayList<>(existingBlocks);
            existingBlocks.removeIf(b -> b.getId().equals(id));
        }
        
        for (TimeBlock existing : existingBlocks) {
            boolean overlaps = false;
            
            if ("recurring".equals(type) && "recurring".equals(existing.getType())) {
                // Both recurring - check same day of week
                if (dayOfWeek.equals(existing.getDayOfWeek())) {
                    overlaps = start.isBefore(existing.getEndTime()) && end.isAfter(existing.getStartTime());
                }
            } else if ("one-time".equals(type) && "one-time".equals(existing.getType())) {
                // Both one-time - check same date
                if (date != null && date.equals(existing.getDate())) {
                    overlaps = start.isBefore(existing.getEndTime()) && end.isAfter(existing.getStartTime());
                }
            } else if ("recurring".equals(type) && "one-time".equals(existing.getType())) {
                // Recurring (new) vs one-time (existing) — check if existing one-time falls on same dayOfWeek
                if (existing.getDate() != null && existing.getDate().getDayOfWeek().getValue() == dayOfWeek) {
                    overlaps = start.isBefore(existing.getEndTime()) && end.isAfter(existing.getStartTime());
                }
            } else if ("one-time".equals(type) && "recurring".equals(existing.getType())) {
                // One-time (new) vs recurring (existing) — check if new one-time's dayOfWeek matches recurring
                if (date != null && date.getDayOfWeek().getValue() == existing.getDayOfWeek()) {
                    overlaps = start.isBefore(existing.getEndTime()) && end.isAfter(existing.getStartTime());
                }
            }
            
            if (overlaps) {
                throw new TimeBlockOverlapException("Time block overlaps with existing block");
            }
        }
    }
    
    private TimeBlockDTO toDTO(TimeBlock block) {
        int duration = (int) java.time.Duration.between(block.getStartTime(), block.getEndTime()).toMinutes();
        return new TimeBlockDTO(
                block.getId(),
                block.getType(),
                block.getDayOfWeek(),
                block.getDate(),
                block.getStartTime(),
                block.getEndTime(),
                duration
        );
    }
}