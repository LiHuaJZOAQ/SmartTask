package com.smarttask.service;

import com.smarttask.dto.TimeBlockDTO;
import java.time.LocalDate;
import java.util.List;

public interface TimeBlockService {
    TimeBlockDTO createRecurring(Integer dayOfWeek, String startTime, String endTime, Long userId);
    TimeBlockDTO createOneTime(LocalDate date, String startTime, String endTime, Long userId);
    TimeBlockDTO updateTimeBlock(Long id, String startTime, String endTime, Long userId);
    void deleteTimeBlock(Long id, Long userId);
    List<TimeBlockDTO> getAll(Long userId);
    List<TimeBlockDTO> getWeeklyOverview(LocalDate weekStart, Long userId);
}