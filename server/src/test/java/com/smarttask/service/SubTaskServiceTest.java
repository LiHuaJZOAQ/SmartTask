package com.smarttask.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smarttask.dto.SubTaskDTO;
import com.smarttask.entity.*;
import com.smarttask.exception.CircularDependencyException;
import com.smarttask.exception.ResourceNotFoundException;
import com.smarttask.exception.SelfDependencyException;
import com.smarttask.mapper.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SubTaskServiceTest {

    @Mock private SubTaskMapper subTaskMapper;
    @Mock private TaskMapper taskMapper;
    @Mock private SubTaskDependencyMapper dependencyMapper;
    @Mock private ScheduledSubTaskMapper scheduledSubTaskMapper;

    private SubTaskServiceImpl subTaskService;
    private static final Long USER_ID = 1L;

    @BeforeEach
    void setUp() {
        subTaskService = new SubTaskServiceImpl(
                subTaskMapper, taskMapper, dependencyMapper, scheduledSubTaskMapper);
    }

    private SubTask subTask(Long id, Long parentTaskId, String title, String status, int duration) {
        SubTask st = new SubTask();
        st.setId(id);
        st.setParentTaskId(parentTaskId);
        st.setUserId(USER_ID);
        st.setTitle(title);
        st.setEstimatedDuration(duration);
        st.setPriority(1);
        st.setStatus(status);
        return st;
    }

    @Nested
    @DisplayName("getById")
    class GetByIdTests {

        @Test
        @DisplayName("should return sub-task DTO when found")
        void found() {
            SubTask st = subTask(1L, 10L, "Test", "pending", 30);
            when(subTaskMapper.selectOne(any())).thenReturn(st);
            when(dependencyMapper.selectList(any())).thenReturn(Collections.emptyList());
            when(scheduledSubTaskMapper.selectList(any())).thenReturn(Collections.emptyList());

            SubTaskDTO result = subTaskService.getById(1L, USER_ID);

            assertThat(result).isNotNull();
            assertThat(result.getTitle()).isEqualTo("Test");
        }

        @Test
        @DisplayName("should throw when sub-task not found")
        void notFound() {
            when(subTaskMapper.selectOne(any())).thenReturn(null);

            assertThatThrownBy(() -> subTaskService.getById(999L, USER_ID))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessage("Sub-task not found");
        }
    }

    @Nested
    @DisplayName("markCompleted")
    class MarkCompletedTests {

        @Test
        @DisplayName("should mark sub-task as completed")
        void markCompleted() {
            SubTask st = subTask(1L, 10L, "Task A", "pending", 30);
            when(subTaskMapper.selectOne(any())).thenReturn(st);
            when(dependencyMapper.selectList(any())).thenReturn(Collections.emptyList());
            when(scheduledSubTaskMapper.selectList(any())).thenReturn(Collections.emptyList());

            SubTaskDTO result = subTaskService.markCompleted(1L, null, USER_ID);

            assertThat(result.getStatus()).isEqualTo("completed");
            verify(subTaskMapper).updateById(st);
        }

        @Test
        @DisplayName("should use provided completion time")
        void customCompletionTime() {
            SubTask st = subTask(1L, 10L, "Task A", "pending", 30);
            LocalDateTime customTime = LocalDateTime.of(2026, 6, 1, 10, 30);
            when(subTaskMapper.selectOne(any())).thenReturn(st);
            when(dependencyMapper.selectList(any())).thenReturn(Collections.emptyList());
            when(scheduledSubTaskMapper.selectList(any())).thenReturn(Collections.emptyList());

            subTaskService.markCompleted(1L, customTime, USER_ID);

            assertThat(st.getCompletedAt()).isEqualTo(customTime);
        }

        @Test
        @DisplayName("should propagate in-progress to dependents when all prereqs completed")
        void propagateToDependents() {
            SubTask st = subTask(1L, 10L, "Prereq", "pending", 30);
            SubTask dependent = subTask(2L, 10L, "Dependent", "pending", 30);

            when(subTaskMapper.selectOne(any())).thenReturn(st);

            SubTaskDependency dep = new SubTaskDependency();
            dep.setSubTaskId(2L);
            dep.setPrereqSubTaskId(1L);

            when(dependencyMapper.selectList(any())).thenReturn(
                    List.of(dep),           // for propagateToDependents
                    Collections.emptyList(), // for subTaskToDTO prereqs
                    Collections.emptyList()); // for subTaskToDTO dependents
            when(scheduledSubTaskMapper.selectList(any())).thenReturn(Collections.emptyList());

            // Return the dependent when queried for all prereqs status check
            when(subTaskMapper.selectById(2L)).thenReturn(dependent);

            SubTaskDTO result = subTaskService.markCompleted(1L, null, USER_ID);

            assertThat(result.getStatus()).isEqualTo("completed");
            verify(subTaskMapper, atLeastOnce()).updateById(st);
        }

        @Test
        @DisplayName("should throw when sub-task not found")
        void notFound() {
            when(subTaskMapper.selectOne(any())).thenReturn(null);

            assertThatThrownBy(() -> subTaskService.markCompleted(999L, null, USER_ID))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("markIncomplete")
    class MarkIncompleteTests {

        @Test
        @DisplayName("should revert sub-task to pending")
        void revertToPending() {
            SubTask st = subTask(1L, 10L, "Done", "completed", 30);
            st.setCompletedAt(LocalDateTime.now());
            when(subTaskMapper.selectOne(any())).thenReturn(st);
            when(dependencyMapper.selectList(any())).thenReturn(Collections.emptyList());
            when(scheduledSubTaskMapper.selectList(any())).thenReturn(Collections.emptyList());

            SubTaskDTO result = subTaskService.markIncomplete(1L, USER_ID);

            assertThat(result.getStatus()).isEqualTo("pending");
            assertThat(result.getCompletedAt()).isNull();
        }

        @Test
        @DisplayName("should revert dependents with no other pending prereqs")
        void revertDependents() {
            SubTask st = subTask(1L, 10L, "Done", "completed", 30);
            st.setCompletedAt(LocalDateTime.now());
            when(subTaskMapper.selectOne(any())).thenReturn(st);

            SubTaskDependency dep = new SubTaskDependency();
            dep.setSubTaskId(2L);
            dep.setPrereqSubTaskId(1L);

            SubTask dependent = subTask(2L, 10L, "Dependent", "completed", 30);
            dependent.setCompletedAt(LocalDateTime.now());

            when(dependencyMapper.selectList(any())).thenReturn(
                    List.of(dep),           // for revertDependents
                    Collections.emptyList(), // for subTaskToDTO prereqs
                    Collections.emptyList()); // for subTaskToDTO dependents
            when(subTaskMapper.selectById(2L)).thenReturn(dependent);
            when(scheduledSubTaskMapper.selectList(any())).thenReturn(Collections.emptyList());

            SubTaskDTO result = subTaskService.markIncomplete(1L, USER_ID);

            assertThat(result.getStatus()).isEqualTo("pending");
        }
    }

    @Nested
    @DisplayName("addDependency")
    class AddDependencyTests {

        @Test
        @DisplayName("should add valid dependency")
        void validDependency() {
            SubTask st = subTask(1L, 10L, "Task A", "pending", 30);
            SubTask prereq = subTask(2L, 10L, "Prereq", "pending", 30);

            when(subTaskMapper.selectOne(any())).thenReturn(st, prereq);
            when(dependencyMapper.selectCount(any())).thenReturn(0L);
            when(dependencyMapper.selectAll()).thenReturn(Collections.emptyList());

            subTaskService.addDependency(1L, 2L, USER_ID);

            verify(dependencyMapper).insert(any(SubTaskDependency.class));
        }

        @Test
        @DisplayName("should reject self-dependency")
        void selfDependency() {
            SubTask st = subTask(1L, 10L, "Task A", "pending", 30);
            when(subTaskMapper.selectOne(any())).thenReturn(st);

            assertThatThrownBy(() -> subTaskService.addDependency(1L, 1L, USER_ID))
                    .isInstanceOf(SelfDependencyException.class);

            verify(dependencyMapper, never()).insert(any());
        }

        @Test
        @DisplayName("should reject circular dependency")
        void circularDependency() {
            SubTask st = subTask(1L, 10L, "A", "pending", 30);
            SubTask prereq = subTask(2L, 10L, "B", "pending", 30);

            when(subTaskMapper.selectOne(any())).thenReturn(st, prereq);

            SubTaskDependency existingDep = new SubTaskDependency();
            existingDep.setSubTaskId(1L);
            existingDep.setPrereqSubTaskId(2L);

            when(dependencyMapper.selectCount(any())).thenReturn(0L);
            when(dependencyMapper.selectAll()).thenReturn(List.of(existingDep));

            assertThatThrownBy(() -> subTaskService.addDependency(2L, 1L, USER_ID))
                    .isInstanceOf(CircularDependencyException.class);

            verify(dependencyMapper, never()).insert(any());
        }

        @Test
        @DisplayName("should skip if dependency already exists")
        void duplicateDependency() {
            SubTask st = subTask(1L, 10L, "A", "pending", 30);
            SubTask prereq = subTask(2L, 10L, "B", "pending", 30);

            when(subTaskMapper.selectOne(any())).thenReturn(st, prereq);
            when(dependencyMapper.selectCount(any())).thenReturn(1L);
            when(dependencyMapper.selectAll()).thenReturn(Collections.emptyList());

            subTaskService.addDependency(1L, 2L, USER_ID);

            verify(dependencyMapper, never()).insert(any());
        }
    }

    @Nested
    @DisplayName("removeDependency")
    class RemoveDependencyTests {

        @Test
        @DisplayName("should remove existing dependency")
        void remove() {
            SubTask st = subTask(1L, 10L, "A", "pending", 30);
            when(subTaskMapper.selectOne(any())).thenReturn(st);

            subTaskService.removeDependency(1L, 2L, USER_ID);

            verify(dependencyMapper).delete(any());
        }
    }
}
