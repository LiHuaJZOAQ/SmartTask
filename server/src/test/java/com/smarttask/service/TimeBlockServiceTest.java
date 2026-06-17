package com.smarttask.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smarttask.dto.TimeBlockDTO;
import com.smarttask.entity.TimeBlock;
import com.smarttask.exception.ResourceNotFoundException;
import com.smarttask.exception.TimeBlockOverlapException;
import com.smarttask.mapper.ScheduledSubTaskMapper;
import com.smarttask.mapper.TimeBlockMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TimeBlockServiceTest {

    @Mock private TimeBlockMapper timeBlockMapper;
    @Mock private ScheduledSubTaskMapper scheduledSubTaskMapper;

    private TimeBlockServiceImpl timeBlockService;
    private static final Long USER_ID = 1L;

    @BeforeEach
    void setUp() {
        timeBlockService = new TimeBlockServiceImpl(timeBlockMapper, scheduledSubTaskMapper);
    }

    private TimeBlock block(Long id, String type, Integer dayOfWeek, LocalDate date,
                            LocalTime start, LocalTime end) {
        TimeBlock tb = new TimeBlock();
        tb.setId(id);
        tb.setUserId(USER_ID);
        tb.setType(type);
        tb.setDayOfWeek(dayOfWeek);
        tb.setDate(date);
        tb.setStartTime(start);
        tb.setEndTime(end);
        return tb;
    }

    @Nested
    @DisplayName("createRecurring")
    class CreateRecurringTests {

        @Test
        @DisplayName("should create recurring time block")
        void create() {
            when(timeBlockMapper.selectList(any())).thenReturn(Collections.emptyList());
            when(timeBlockMapper.insert(any())).thenReturn(1);

            TimeBlockDTO result = timeBlockService.createRecurring(1, "09:00", "12:00", USER_ID);

            assertThat(result).isNotNull();
            assertThat(result.getType()).isEqualTo("recurring");
            assertThat(result.getDayOfWeek()).isEqualTo(1);
        }

        @Test
        @DisplayName("should reject overlapping recurring block")
        void overlap() {
            TimeBlock existing = block(1L, "recurring", 1, null,
                    LocalTime.of(9, 0), LocalTime.of(12, 0));
            when(timeBlockMapper.selectList(any())).thenReturn(List.of(existing));

            assertThatThrownBy(() -> timeBlockService.createRecurring(1, "10:00", "11:00", USER_ID))
                    .isInstanceOf(TimeBlockOverlapException.class)
                    .hasMessage("Time block overlaps with existing block");
        }

        @Test
        @DisplayName("should accept adjacent recurring block")
        void adjacent() {
            TimeBlock existing = block(1L, "recurring", 1, null,
                    LocalTime.of(9, 0), LocalTime.of(12, 0));
            when(timeBlockMapper.selectList(any())).thenReturn(List.of(existing));
            when(timeBlockMapper.insert(any())).thenReturn(1);

            TimeBlockDTO result = timeBlockService.createRecurring(1, "12:00", "14:00", USER_ID);

            assertThat(result).isNotNull();
        }

        @Test
        @DisplayName("should reject duration below 15 minutes")
        void durationTooShort() {
            assertThatThrownBy(() -> timeBlockService.createRecurring(1, "09:00", "09:10", USER_ID))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("must be between 15 and 1440");
        }

        @Test
        @DisplayName("should accept duration at max allowed (1439 min)")
        void durationMaxAllowed() {
            when(timeBlockMapper.selectList(any())).thenReturn(Collections.emptyList());
            when(timeBlockMapper.insert(any())).thenReturn(1);

            TimeBlockDTO result = timeBlockService.createRecurring(1, "00:00", "23:59", USER_ID);

            assertThat(result).isNotNull();
        }
    }

    @Nested
    @DisplayName("createOneTime")
    class CreateOneTimeTests {

        @Test
        @DisplayName("should create one-time time block")
        void create() {
            when(timeBlockMapper.selectList(any())).thenReturn(Collections.emptyList());
            when(timeBlockMapper.insert(any())).thenReturn(1);

            TimeBlockDTO result = timeBlockService.createOneTime(
                    LocalDate.of(2026, 6, 15), "14:00", "16:00", USER_ID);

            assertThat(result).isNotNull();
            assertThat(result.getType()).isEqualTo("one-time");
        }

        @Test
        @DisplayName("should reject overlapping one-time block")
        void overlap() {
            TimeBlock existing = block(1L, "one-time", null, LocalDate.of(2026, 6, 15),
                    LocalTime.of(14, 0), LocalTime.of(16, 0));
            when(timeBlockMapper.selectList(any())).thenReturn(List.of(existing));

            assertThatThrownBy(() -> timeBlockService.createOneTime(
                    LocalDate.of(2026, 6, 15), "15:00", "17:00", USER_ID))
                    .isInstanceOf(TimeBlockOverlapException.class);
        }
    }

    @Nested
    @DisplayName("updateTimeBlock")
    class UpdateTimeBlockTests {

        @Test
        @DisplayName("should update existing time block")
        void update() {
            TimeBlock existing = block(1L, "recurring", 1, null,
                    LocalTime.of(9, 0), LocalTime.of(12, 0));
            when(timeBlockMapper.selectOne(any())).thenReturn(existing);
            when(timeBlockMapper.selectList(any())).thenReturn(Collections.emptyList());

            TimeBlockDTO result = timeBlockService.updateTimeBlock(1L, "10:00", "13:00", USER_ID);

            assertThat(result.getStartTime()).isEqualTo(LocalTime.of(10, 0));
        }

        @Test
        @DisplayName("should throw when not found")
        void notFound() {
            when(timeBlockMapper.selectOne(any())).thenReturn(null);

            assertThatThrownBy(() -> timeBlockService.updateTimeBlock(999L, "10:00", "13:00", USER_ID))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("deleteTimeBlock")
    class DeleteTimeBlockTests {

        @Test
        @DisplayName("should delete existing time block")
        void delete() {
            TimeBlock existing = block(1L, "recurring", 1, null,
                    LocalTime.of(9, 0), LocalTime.of(12, 0));
            when(timeBlockMapper.selectOne(any())).thenReturn(existing);

            timeBlockService.deleteTimeBlock(1L, USER_ID);

            verify(timeBlockMapper).deleteById(1L);
        }

        @Test
        @DisplayName("should throw when not found")
        void notFound() {
            when(timeBlockMapper.selectOne(any())).thenReturn(null);

            assertThatThrownBy(() -> timeBlockService.deleteTimeBlock(999L, USER_ID))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("getAll")
    class GetAllTests {

        @Test
        @DisplayName("should return all time blocks for user")
        void all() {
            TimeBlock tb1 = block(1L, "recurring", 1, null,
                    LocalTime.of(9, 0), LocalTime.of(12, 0));
            when(timeBlockMapper.selectList(any())).thenReturn(List.of(tb1));

            List<TimeBlockDTO> result = timeBlockService.getAll(USER_ID);

            assertThat(result).hasSize(1);
        }

        @Test
        @DisplayName("should return empty list when no blocks")
        void empty() {
            when(timeBlockMapper.selectList(any())).thenReturn(Collections.emptyList());

            List<TimeBlockDTO> result = timeBlockService.getAll(USER_ID);

            assertThat(result).isEmpty();
        }
    }

    @Nested
    @DisplayName("getWeeklyOverview")
    class GetWeeklyOverviewTests {

        @Test
        @DisplayName("should return weekly overview with recurring and one-time blocks")
        void weekly() {
            TimeBlock recurring = block(1L, "recurring", 2, null,
                    LocalTime.of(9, 0), LocalTime.of(12, 0));

            LocalDate weekStart = LocalDate.of(2026, 6, 1); // Monday
            when(timeBlockMapper.selectList(any())).thenReturn(
                    List.of(recurring), Collections.emptyList());

            List<TimeBlockDTO> result = timeBlockService.getWeeklyOverview(weekStart, USER_ID);

            assertThat(result).allMatch(dto -> dto.getDate().getDayOfWeek().getValue() == 2);
        }
    }

    @Nested
    @DisplayName("overlap validation")
    class OverlapValidationTests {

        @Test
        @DisplayName("should detect recurring vs recurring overlap")
        void recurringVsRecurring() {
            TimeBlock existing = block(1L, "recurring", 1, null,
                    LocalTime.of(9, 0), LocalTime.of(12, 0));
            when(timeBlockMapper.selectList(any())).thenReturn(List.of(existing));

            assertThatThrownBy(() -> timeBlockService.createRecurring(1, "10:00", "11:00", USER_ID))
                    .isInstanceOf(TimeBlockOverlapException.class);
        }

        @Test
        @DisplayName("should detect one-time vs one-time overlap")
        void oneTimeVsOneTime() {
            TimeBlock existing = block(1L, "one-time", null, LocalDate.of(2026, 6, 15),
                    LocalTime.of(14, 0), LocalTime.of(16, 0));
            when(timeBlockMapper.selectList(any())).thenReturn(List.of(existing));

            assertThatThrownBy(() -> timeBlockService.createOneTime(
                    LocalDate.of(2026, 6, 15), "15:00", "17:00", USER_ID))
                    .isInstanceOf(TimeBlockOverlapException.class);
        }

        @Test
        @DisplayName("should detect recurring vs one-time overlap")
        void recurringVsOneTime() {
            TimeBlock existing = block(1L, "recurring", 3, null,
                    LocalTime.of(9, 0), LocalTime.of(12, 0));
            when(timeBlockMapper.selectList(any())).thenReturn(List.of(existing));

            LocalDate wednesday = LocalDate.of(2026, 6, 17); // Wednesday
            assertThatThrownBy(() -> timeBlockService.createOneTime(
                    wednesday, "10:00", "11:00", USER_ID))
                    .isInstanceOf(TimeBlockOverlapException.class);
        }

        @Test
        @DisplayName("should detect one-time vs recurring overlap")
        void oneTimeVsRecurring() {
            LocalDate wednesday = LocalDate.of(2026, 6, 17); // Wednesday
            TimeBlock existing = block(1L, "one-time", null, wednesday,
                    LocalTime.of(14, 0), LocalTime.of(16, 0));
            when(timeBlockMapper.selectList(any())).thenReturn(List.of(existing));

            assertThatThrownBy(() -> timeBlockService.createRecurring(3, "15:00", "17:00", USER_ID))
                    .isInstanceOf(TimeBlockOverlapException.class);
        }

        @Test
        @DisplayName("should not reject non-overlapping blocks on different days")
        void nonOverlappingDifferentDays() {
            TimeBlock existing = block(1L, "recurring", 1, null,
                    LocalTime.of(9, 0), LocalTime.of(12, 0));
            when(timeBlockMapper.selectList(any())).thenReturn(List.of(existing));
            when(timeBlockMapper.insert(any())).thenReturn(1);

            TimeBlockDTO result = timeBlockService.createRecurring(3, "09:00", "12:00", USER_ID);
            assertThat(result).isNotNull();
        }

        @Test
        @DisplayName("should not reject non-overlapping blocks on same day different time")
        void nonOverlappingDifferentTime() {
            TimeBlock existing = block(1L, "recurring", 1, null,
                    LocalTime.of(9, 0), LocalTime.of(12, 0));
            when(timeBlockMapper.selectList(any())).thenReturn(List.of(existing));
            when(timeBlockMapper.insert(any())).thenReturn(1);

            TimeBlockDTO result = timeBlockService.createRecurring(1, "14:00", "16:00", USER_ID);
            assertThat(result).isNotNull();
        }

        @Test
        @DisplayName("should reject one-time block with start after end")
        void startAfterEnd() {
            assertThatThrownBy(() -> timeBlockService.createOneTime(
                    LocalDate.of(2026, 6, 15), "16:00", "14:00", USER_ID))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("must be between 15 and 1440");
        }
    }

    @Nested
    @DisplayName("update validation")
    class UpdateValidationTests {

        @Test
        @DisplayName("should reject update with duration too short")
        void updateDurationTooShort() {
            TimeBlock existing = block(1L, "recurring", 1, null,
                    LocalTime.of(9, 0), LocalTime.of(12, 0));
            when(timeBlockMapper.selectOne(any())).thenReturn(existing);

            assertThatThrownBy(() -> timeBlockService.updateTimeBlock(1L, "09:00", "09:05", USER_ID))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("must be between 15 and 1440");
        }

        @Test
        @DisplayName("should update without overlapping self")
        void updateSelfNoOverlap() {
            TimeBlock existing = block(1L, "recurring", 1, null,
                    LocalTime.of(9, 0), LocalTime.of(12, 0));

            when(timeBlockMapper.selectOne(any())).thenReturn(existing);
            when(timeBlockMapper.selectList(any())).thenReturn(List.of(existing));
            when(timeBlockMapper.updateById(any())).thenReturn(1);

            TimeBlockDTO result = timeBlockService.updateTimeBlock(1L, "10:00", "13:00", USER_ID);

            assertThat(result.getStartTime()).isEqualTo(LocalTime.of(10, 0));
        }
    }
}
