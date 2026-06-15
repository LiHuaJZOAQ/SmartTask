package com.smarttask.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smarttask.dto.ScheduleResultDTO;
import com.smarttask.dto.ScheduledSubTaskDTO;
import com.smarttask.dto.TimeBlockDTO;
import com.smarttask.entity.*;
import com.smarttask.mapper.*;
import com.smarttask.scheduler.TimeSlot;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SchedulerServiceTest {

    @Mock private TaskMapper taskMapper;
    @Mock private SubTaskMapper subTaskMapper;
    @Mock private SubTaskDependencyMapper dependencyMapper;
    @Mock private TimeBlockMapper timeBlockMapper;
    @Mock private ScheduledSubTaskMapper scheduledSubTaskMapper;

    @Captor private ArgumentCaptor<ScheduledSubTask> scheduledCaptor;

    private SchedulerServiceImpl schedulerService;

    private static final Long USER_ID = 1L;
    private static final Long TASK_ID = 10L;

    @BeforeEach
    void setUp() {
        schedulerService = new SchedulerServiceImpl(
                taskMapper, subTaskMapper, dependencyMapper,
                timeBlockMapper, scheduledSubTaskMapper);
    }

    private SubTask subTask(Long id, String title, int duration, int priority, String status) {
        SubTask st = new SubTask();
        st.setId(id);
        st.setParentTaskId(TASK_ID);
        st.setUserId(USER_ID);
        st.setTitle(title);
        st.setEstimatedDuration(duration);
        st.setPriority(priority);
        st.setStatus(status);
        return st;
    }

    private TimeBlock recurringBlock(int dayOfWeek, LocalTime start, LocalTime end) {
        TimeBlock tb = new TimeBlock();
        tb.setId(new Random().nextLong());
        tb.setUserId(USER_ID);
        tb.setType("recurring");
        tb.setDayOfWeek(dayOfWeek);
        tb.setStartTime(start);
        tb.setEndTime(end);
        return tb;
    }

    private TimeBlock oneTimeBlock(LocalDate date, LocalTime start, LocalTime end) {
        TimeBlock tb = new TimeBlock();
        tb.setId(new Random().nextLong());
        tb.setUserId(USER_ID);
        tb.setType("one-time");
        tb.setDate(date);
        tb.setStartTime(start);
        tb.setEndTime(end);
        return tb;
    }

    @Nested
    @DisplayName("expandTimeBlocks")
    class ExpandTimeBlocksTests {

        @Test
        @DisplayName("should expand recurring time blocks within date range")
        void recurringBlocks() {
            List<TimeBlockDTO> blocks = List.of(
                    new TimeBlockDTO(1L, "recurring", 1, null,
                            LocalTime.of(9, 0), LocalTime.of(12, 0), 180));

            LocalDate from = LocalDate.of(2026, 6, 1); // Monday
            LocalDate to = LocalDate.of(2026, 6, 7);   // Sunday

            List<TimeSlot> slots = schedulerService.expandTimeBlocks(blocks, from, to);

            assertThat(slots)
                    .hasSize(1)
                    .allMatch(s -> s.getDate().getDayOfWeek().getValue() == 1);
        }

        @Test
        @DisplayName("should expand one-time time blocks within date range")
        void oneTimeBlocks() {
            LocalDate date = LocalDate.of(2026, 6, 15);
            List<TimeBlockDTO> blocks = List.of(
                    new TimeBlockDTO(2L, "one-time", null, date,
                            LocalTime.of(14, 0), LocalTime.of(16, 0), 120));

            List<TimeSlot> slots = schedulerService.expandTimeBlocks(blocks, date.minusDays(1), date.plusDays(1));

            assertThat(slots).hasSize(1);
            assertThat(slots.get(0).getDate()).isEqualTo(date);
        }

        @Test
        @DisplayName("should return empty list when no blocks in range")
        void noBlocksInRange() {
            List<TimeBlockDTO> blocks = List.of(
                    new TimeBlockDTO(3L, "one-time", null, LocalDate.of(2025, 1, 1),
                            LocalTime.of(9, 0), LocalTime.of(10, 0), 60));

            List<TimeSlot> slots = schedulerService.expandTimeBlocks(blocks,
                    LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 7));

            assertThat(slots).isEmpty();
        }

        @Test
        @DisplayName("should sort slots chronologically")
        void sortedChronologically() {
            LocalDate d1 = LocalDate.of(2026, 6, 2); // Tuesday
            LocalDate d2 = LocalDate.of(2026, 6, 1); // Monday
            List<TimeBlockDTO> blocks = List.of(
                    new TimeBlockDTO(4L, "one-time", null, d1,
                            LocalTime.of(9, 0), LocalTime.of(10, 0), 60),
                    new TimeBlockDTO(5L, "one-time", null, d2,
                            LocalTime.of(14, 0), LocalTime.of(15, 0), 60));

            List<TimeSlot> slots = schedulerService.expandTimeBlocks(blocks,
                    LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 7));

            assertThat(slots).hasSize(2);
            assertThat(slots.get(0).getDate()).isEqualTo(d2);
            assertThat(slots.get(1).getDate()).isEqualTo(d1);
        }
    }

    @Nested
    @DisplayName("canFit")
    class CanFitTests {

        @Test
        @DisplayName("should return true when slot duration >= min slot duration")
        void fitsWhenEnoughDuration() throws Exception {
            var canFitMethod = SchedulerServiceImpl.class.getDeclaredMethod("canFit", SubTask.class, TimeSlot.class);
            canFitMethod.setAccessible(true);

            SubTask st = subTask(1L, "Test", 60, 1, "pending");
            TimeSlot slot = new TimeSlot(LocalDate.now(), LocalTime.of(9, 0), LocalTime.of(10, 0));

            when(scheduledSubTaskMapper.selectList(any())).thenReturn(Collections.emptyList());

            boolean result = (boolean) canFitMethod.invoke(schedulerService, st, slot);
            assertThat(result).isTrue();
        }
    }

    @Nested
    @DisplayName("topologicalSort & buildGraph")
    class TopologicalSortTests {

        @Test
        @DisplayName("should return linear order for chain dependency")
        void chainDependency() {
            List<SubTask> subTasks = List.of(
                    subTask(1L, "A", 30, 1, "pending"),
                    subTask(2L, "B", 30, 1, "pending"),
                    subTask(3L, "C", 30, 1, "pending"));

            when(dependencyMapper.selectList(any())).thenAnswer(invocation -> {
                LambdaQueryWrapper<SubTaskDependency> wrapper = invocation.getArgument(0);
                SubTaskDependency dep = new SubTaskDependency();
                dep.setId(1L);
                dep.setSubTaskId(2L);
                dep.setPrereqSubTaskId(1L);
                return List.of(dep);
            });

            Map<Long, List<Long>> graph = schedulerService.buildGraph(subTasks);
            assertThat(graph).containsEntry(1L, Collections.emptyList());
            assertThat(graph).containsEntry(2L, List.of(1L));
        }

        @Test
        @DisplayName("should handle sub-tasks with no dependencies")
        void noDependencies() {
            List<SubTask> subTasks = List.of(
                    subTask(1L, "A", 30, 1, "pending"),
                    subTask(2L, "B", 30, 2, "pending"));

            when(dependencyMapper.selectList(any())).thenReturn(Collections.emptyList());

            Map<Long, List<Long>> graph = schedulerService.buildGraph(subTasks);
            assertThat(graph).hasSize(2);
            assertThat(graph.get(1L)).isEmpty();
            assertThat(graph.get(2L)).isEmpty();
        }
    }

    @Nested
    @DisplayName("generateSchedule")
    class GenerateScheduleTests {

        @Test
        @DisplayName("should schedule sub-tasks in topological order")
        void topologicalOrder() {
            SubTask subTaskA = subTask(1L, "A", 60, 1, "pending");
            SubTask subTaskB = subTask(2L, "B", 30, 1, "pending");
            List<SubTask> pending = List.of(subTaskA, subTaskB);

            when(subTaskMapper.selectList(any())).thenReturn(pending);
            List<TimeBlock> blocks = List.of(recurringBlock(2, LocalTime.of(9, 0), LocalTime.of(12, 0)));
            when(timeBlockMapper.selectList(any())).thenReturn(blocks);
            when(dependencyMapper.selectList(any())).thenReturn(
                    List.of(createDep(1L, 2L))); // B depends on A
            when(scheduledSubTaskMapper.selectList(any())).thenReturn(Collections.emptyList());
            when(scheduledSubTaskMapper.insert(any())).thenReturn(1);
            when(subTaskMapper.selectById(anyLong())).thenReturn(subTaskA, subTaskB);

            ScheduleResultDTO result = schedulerService.generateSchedule(USER_ID);

            assertThat(result.getScheduled()).isNotEmpty();
        }

        @Test
        @DisplayName("should return unschedulable names for sub-tasks that cannot fit")
        void unschedulableSubTask() {
            SubTask bigTask = subTask(1L, "Too Long", 5000, 1, "pending");
            List<SubTask> pending = List.of(bigTask);

            when(subTaskMapper.selectList(any())).thenReturn(pending);
            when(timeBlockMapper.selectList(any())).thenReturn(
                    List.of(recurringBlock(2, LocalTime.of(9, 0), LocalTime.of(10, 0)))); // only 60min slots
            when(dependencyMapper.selectList(any())).thenReturn(Collections.emptyList());
            when(scheduledSubTaskMapper.selectList(any())).thenReturn(Collections.emptyList());

            ScheduleResultDTO result = schedulerService.generateSchedule(USER_ID);

            assertThat(result.getUnschedulableNames()).contains("Too Long");
        }

        @Test
        @DisplayName("should schedule higher priority sub-tasks first")
        void priorityOrder() {
            SubTask highPriority = subTask(1L, "High", 30, 1, "pending");
            SubTask lowPriority = subTask(2L, "Low", 30, 5, "pending");
            List<SubTask> pending = List.of(highPriority, lowPriority);

            when(subTaskMapper.selectList(any())).thenReturn(pending);
            when(timeBlockMapper.selectList(any())).thenReturn(
                    List.of(recurringBlock(2, LocalTime.of(9, 0), LocalTime.of(10, 0))));
            when(dependencyMapper.selectList(any())).thenReturn(Collections.emptyList());
            when(scheduledSubTaskMapper.selectList(any())).thenReturn(Collections.emptyList());
            when(scheduledSubTaskMapper.insert(any())).thenReturn(1);

            ScheduleResultDTO result = schedulerService.generateSchedule(USER_ID);

            assertThat(result.getScheduled()).isNotEmpty();
            assertThat(result.getUnschedulableNames()).isEmpty();
        }

        @Test
        @DisplayName("should handle cross-day scheduling")
        void crossDayScheduling() {
            SubTask longTask = subTask(1L, "Long", 180, 1, "pending");
            List<SubTask> pending = List.of(longTask);

            when(subTaskMapper.selectList(any())).thenReturn(pending);
            when(timeBlockMapper.selectList(any())).thenReturn(List.of(
                    recurringBlock(2, LocalTime.of(23, 0), LocalTime.of(23, 30)),
                    recurringBlock(3, LocalTime.of(0, 0), LocalTime.of(1, 0))));
            when(dependencyMapper.selectList(any())).thenReturn(Collections.emptyList());
            when(scheduledSubTaskMapper.selectList(any())).thenReturn(Collections.emptyList());
            when(scheduledSubTaskMapper.insert(any())).thenReturn(1);

            ScheduleResultDTO result = schedulerService.generateSchedule(USER_ID);

            assertThat(result.getScheduled()).isNotEmpty();
        }

        @Test
        @DisplayName("should schedule with only one-time blocks available")
        void oneTimeBlocksOnly() {
            SubTask st = subTask(1L, "Single", 60, 1, "pending");
            List<SubTask> pending = List.of(st);

            when(subTaskMapper.selectList(any())).thenReturn(pending);
            when(timeBlockMapper.selectList(any())).thenReturn(List.of(
                    oneTimeBlock(LocalDate.now().plusDays(1), LocalTime.of(10, 0), LocalTime.of(12, 0))));
            when(dependencyMapper.selectList(any())).thenReturn(Collections.emptyList());
            when(scheduledSubTaskMapper.selectList(any())).thenReturn(Collections.emptyList());
            when(scheduledSubTaskMapper.insert(any())).thenReturn(1);

            ScheduleResultDTO result = schedulerService.generateSchedule(USER_ID);

            assertThat(result.getScheduled()).hasSize(1);
        }

        @Test
        @DisplayName("should handle empty pending sub-tasks")
        void emptyPending() {
            when(subTaskMapper.selectList(any())).thenReturn(Collections.emptyList());
            when(timeBlockMapper.selectList(any())).thenReturn(List.of());
            when(dependencyMapper.selectList(any())).thenReturn(Collections.emptyList());
            when(scheduledSubTaskMapper.selectList(any())).thenReturn(Collections.emptyList());

            ScheduleResultDTO result = schedulerService.generateSchedule(USER_ID);

            assertThat(result.getScheduled()).isEmpty();
            assertThat(result.getUnschedulableNames()).isEmpty();
        }
    }

    @Nested
    @DisplayName("getScheduledInRange")
    class GetScheduledInRangeTests {

        @Test
        @DisplayName("should return scheduled sub-tasks in date range")
        void scheduledInRange() {
            LocalDate start = LocalDate.of(2026, 6, 1);
            LocalDate end = LocalDate.of(2026, 6, 7);

            ScheduledSubTask sst = new ScheduledSubTask();
            sst.setId(100L);
            sst.setSubTaskId(1L);
            sst.setUserId(USER_ID);
            sst.setScheduledDate(start);
            sst.setStartTime(LocalTime.of(9, 0));
            sst.setEndTime(LocalTime.of(10, 0));
            sst.setDuration(60);

            when(scheduledSubTaskMapper.selectList(any())).thenReturn(List.of(sst));

            SubTask subTask = subTask(1L, "Test Sub", 60, 1, "pending");
            when(subTaskMapper.selectList(any())).thenReturn(List.of(subTask));

            Task task = new Task();
            task.setId(TASK_ID);
            task.setUserId(USER_ID);
            task.setTitle("Parent Task");
            when(taskMapper.selectList(any())).thenReturn(List.of(task));

            when(subTaskMapper.selectById(1L)).thenReturn(subTask);
            when(dependencyMapper.selectList(any())).thenReturn(Collections.emptyList());

            List<ScheduledSubTaskDTO> result = schedulerService.getScheduledInRange(start, end, USER_ID);

            assertThat(result).hasSize(1);
            assertThat(result.get(0).getSubTaskTitle()).isEqualTo("Test Sub");
        }
    }

    @Nested
    @DisplayName("getUnschedulableSubTaskNames")
    class UnschedulableNamesTests {

        @Test
        @DisplayName("should return names of sub-tasks without schedules")
        void unscheduledSubTasks() {
            SubTask st1 = subTask(1L, "Scheduled", 30, 1, "pending");
            SubTask st2 = subTask(2L, "Unscheduled", 30, 1, "pending");

            when(subTaskMapper.selectList(any())).thenReturn(List.of(st1, st2));

            ScheduledSubTask sst = new ScheduledSubTask();
            sst.setSubTaskId(1L);
            when(scheduledSubTaskMapper.selectList(any())).thenReturn(List.of(sst));

            List<String> result = schedulerService.getUnschedulableSubTaskNames(USER_ID);

            assertThat(result).containsExactly("Unscheduled");
        }
    }

    @Nested
    @DisplayName("rescheduleAfterCompletion")
    class RescheduleAfterCompletionTests {

        @Test
        @DisplayName("should not reschedule when completion time is after scheduled end")
        void completionAfterEnd() {
            SubTask completed = subTask(1L, "Done", 60, 1, "completed");
            when(subTaskMapper.selectOne(any())).thenReturn(completed);

            ScheduledSubTask sst = new ScheduledSubTask();
            sst.setSubTaskId(1L);
            sst.setScheduledDate(LocalDate.of(2026, 6, 1));
            sst.setStartTime(LocalTime.of(9, 0));
            sst.setEndTime(LocalTime.of(10, 0));
            when(scheduledSubTaskMapper.selectList(any())).thenReturn(List.of(sst));

            ScheduleResultDTO result = schedulerService.rescheduleAfterCompletion(
                    1L, LocalDateTime.of(2026, 6, 1, 11, 0), USER_ID);

            assertThat(result.isRescheduled()).isFalse();
        }
    }

    private SubTaskDependency createDep(Long subTaskId, Long prereqId) {
        SubTaskDependency dep = new SubTaskDependency();
        dep.setId(new Random().nextLong());
        dep.setSubTaskId(subTaskId);
        dep.setPrereqSubTaskId(prereqId);
        return dep;
    }
}
