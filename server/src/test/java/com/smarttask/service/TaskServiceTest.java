package com.smarttask.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smarttask.dto.*;
import com.smarttask.entity.*;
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
class TaskServiceTest {

    @Mock private TaskMapper taskMapper;
    @Mock private SubTaskMapper subTaskMapper;
    @Mock private SubTaskDependencyMapper dependencyMapper;

    private TaskServiceImpl taskService;
    private static final Long USER_ID = 1L;

    @BeforeEach
    void setUp() {
        taskService = new TaskServiceImpl(taskMapper, subTaskMapper, dependencyMapper);
    }

    private SubTask subTask(Long id, Long taskId, String title, int duration, int priority, String status) {
        SubTask st = new SubTask();
        st.setId(id);
        st.setParentTaskId(taskId);
        st.setUserId(USER_ID);
        st.setTitle(title);
        st.setEstimatedDuration(duration);
        st.setPriority(priority);
        st.setStatus(status);
        return st;
    }

    private Task task(Long id, String title, int duration, int priority, String status) {
        Task t = new Task();
        t.setId(id);
        t.setUserId(USER_ID);
        t.setTitle(title);
        t.setEstimatedDuration(duration);
        t.setPriority(priority);
        t.setStatus(status);
        return t;
    }

    @Nested
    @DisplayName("createTask")
    class CreateTaskTests {

        @Test
        @DisplayName("should create task with sub-tasks")
        void create() {
            CreateTaskRequest request = new CreateTaskRequest();
            request.setTitle("Test Task");
            request.setDescription("A test task");
            request.setEstimatedDuration(120);
            request.setPriority(2);

            SubTaskInput input = new SubTaskInput();
            input.setTitle("Sub 1");
            input.setEstimatedDuration(60);
            input.setPriority(2);
            input.setTempId("uuid-1");
            request.setSubTasks(List.of(input));

            when(taskMapper.insert(any())).thenAnswer(invocation -> {
                Task t = invocation.getArgument(0);
                t.setId(100L);
                return 1;
            });

            when(subTaskMapper.insert(any())).thenAnswer(invocation -> {
                SubTask st = invocation.getArgument(0);
                st.setId(200L);
                return 1;
            });

            when(subTaskMapper.selectList(any())).thenReturn(List.of(
                    subTask(200L, 100L, "Sub 1", 60, 2, "pending")));
            when(taskMapper.selectOne(any())).thenReturn(task(100L, "Test Task", 120, 2, "pending"));
            when(dependencyMapper.selectList(any())).thenReturn(Collections.emptyList());

            TaskDTO result = taskService.createTask(request, USER_ID);

            assertThat(result).isNotNull();
            assertThat(result.getTitle()).isEqualTo("Test Task");
            assertThat(result.getSubTasks()).hasSize(1);
        }

        @Test
        @DisplayName("should reject sub-task duration sum exceeding 110% of parent")
        void durationSumExceeds() {
            CreateTaskRequest request = new CreateTaskRequest();
            request.setTitle("Test");
            request.setEstimatedDuration(100);
            request.setPriority(1);

            SubTaskInput st1 = new SubTaskInput();
            st1.setTitle("Sub A");
            st1.setEstimatedDuration(60);
            st1.setTempId("uuid-1");

            SubTaskInput st2 = new SubTaskInput();
            st2.setTitle("Sub B");
            st2.setEstimatedDuration(60);
            st2.setTempId("uuid-2");

            request.setSubTasks(List.of(st1, st2));

            assertThatThrownBy(() -> taskService.createTask(request, USER_ID))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("exceeds parent task duration");
        }

        @Test
        @DisplayName("should create dependencies when provided")
        void createWithDependencies() {
            CreateTaskRequest request = new CreateTaskRequest();
            request.setTitle("Dep Task");
            request.setEstimatedDuration(120);
            request.setPriority(1);

            SubTaskInput sub1 = new SubTaskInput();
            sub1.setTitle("Step 1");
            sub1.setEstimatedDuration(60);
            sub1.setTempId("uuid-1");

            SubTaskInput sub2 = new SubTaskInput();
            sub2.setTitle("Step 2");
            sub2.setEstimatedDuration(60);
            sub2.setTempId("uuid-2");

            request.setSubTasks(List.of(sub1, sub2));

            SubTaskDependencyInput depInput = new SubTaskDependencyInput();
            depInput.setSubTaskTempId("uuid-2");
            depInput.setPrereqSubTaskTempId("uuid-1");
            request.setDependencies(List.of(depInput));

            when(taskMapper.insert(any())).thenAnswer(invocation -> {
                Task t = invocation.getArgument(0);
                t.setId(100L);
                return 1;
            });

            when(subTaskMapper.insert(any())).thenAnswer(invocation -> {
                SubTask st = invocation.getArgument(0);
                if (st.getTitle().equals("Step 1")) st.setId(200L);
                else st.setId(201L);
                return 1;
            });

            when(subTaskMapper.selectList(any())).thenReturn(List.of(
                    subTask(200L, 100L, "Step 1", 60, 1, "pending"),
                    subTask(201L, 100L, "Step 2", 60, 1, "pending")));
            when(taskMapper.selectOne(any())).thenReturn(task(100L, "Dep Task", 120, 1, "pending"));
            when(dependencyMapper.selectList(any())).thenReturn(Collections.emptyList());
            when(dependencyMapper.selectAll()).thenReturn(Collections.emptyList());

            TaskDTO result = taskService.createTask(request, USER_ID);

            assertThat(result).isNotNull();
            verify(dependencyMapper).insert(any(SubTaskDependency.class));
        }

        @Test
        @DisplayName("should reject self-dependency")
        void selfDependency() {
            CreateTaskRequest request = new CreateTaskRequest();
            request.setTitle("Self Dep");
            request.setEstimatedDuration(60);
            request.setPriority(1);

            SubTaskInput sub = new SubTaskInput();
            sub.setTitle("Only");
            sub.setEstimatedDuration(30);
            sub.setTempId("uuid-1");
            request.setSubTasks(List.of(sub));

            SubTaskDependencyInput dep = new SubTaskDependencyInput();
            dep.setSubTaskTempId("uuid-1");
            dep.setPrereqSubTaskTempId("uuid-1");
            request.setDependencies(List.of(dep));

            when(taskMapper.insert(any())).thenAnswer(invocation -> {
                Task t = invocation.getArgument(0);
                t.setId(100L);
                return 1;
            });

            when(subTaskMapper.insert(any())).thenAnswer(invocation -> {
                SubTask st = invocation.getArgument(0);
                st.setId(200L);
                return 1;
            });

            assertThatThrownBy(() -> taskService.createTask(request, USER_ID))
                    .isInstanceOf(SelfDependencyException.class);
        }

        @Test
        @DisplayName("should allow duration sum within 110% tolerance")
        void durationSumWithinTolerance() {
            CreateTaskRequest request = new CreateTaskRequest();
            request.setTitle("Tolerant Task");
            request.setEstimatedDuration(100);
            request.setPriority(1);

            SubTaskInput st = new SubTaskInput();
            st.setTitle("Sub");
            st.setEstimatedDuration(110);
            st.setTempId("uuid-1");
            request.setSubTasks(List.of(st));

            when(taskMapper.insert(any())).thenAnswer(invocation -> {
                Task t = invocation.getArgument(0);
                t.setId(100L);
                return 1;
            });
            when(subTaskMapper.insert(any())).thenAnswer(invocation -> {
                SubTask s = invocation.getArgument(0);
                s.setId(200L);
                return 1;
            });
            when(taskMapper.selectOne(any())).thenReturn(task(100L, "Tolerant Task", 100, 1, "pending"));
            when(subTaskMapper.selectList(any())).thenReturn(List.of(
                    subTask(200L, 100L, "Sub", 110, 1, "pending")));
            when(dependencyMapper.selectList(any())).thenReturn(Collections.emptyList());

            TaskDTO result = taskService.createTask(request, USER_ID);
            assertThat(result).isNotNull();
        }

        @Test
        @DisplayName("should skip dependencies with invalid tempIds")
        void skipInvalidTempIds() {
            CreateTaskRequest request = new CreateTaskRequest();
            request.setTitle("Bad Deps");
            request.setEstimatedDuration(60);
            request.setPriority(1);

            SubTaskInput st = new SubTaskInput();
            st.setTitle("Sub");
            st.setEstimatedDuration(30);
            st.setTempId("uuid-1");
            request.setSubTasks(List.of(st));

            SubTaskDependencyInput dep = new SubTaskDependencyInput();
            dep.setSubTaskTempId("uuid-unknown");
            dep.setPrereqSubTaskTempId("uuid-1");
            request.setDependencies(List.of(dep));

            when(taskMapper.insert(any())).thenAnswer(invocation -> {
                Task t = invocation.getArgument(0);
                t.setId(100L);
                return 1;
            });
            when(subTaskMapper.insert(any())).thenAnswer(invocation -> {
                SubTask s = invocation.getArgument(0);
                s.setId(200L);
                return 1;
            });
            when(taskMapper.selectOne(any())).thenReturn(task(100L, "Bad Deps", 60, 1, "pending"));
            when(subTaskMapper.selectList(any())).thenReturn(List.of(
                    subTask(200L, 100L, "Sub", 30, 1, "pending")));
            when(dependencyMapper.selectList(any())).thenReturn(Collections.emptyList());

            TaskDTO result = taskService.createTask(request, USER_ID);
            assertThat(result).isNotNull();
        }
    }

    @Nested
    @DisplayName("updateTask")
    class UpdateTaskTests {

        @Test
        @DisplayName("should update task fields")
        void update() {
            Task existing = task(1L, "Old", 60, 1, "pending");
            when(taskMapper.selectOne(any())).thenReturn(existing);

            UpdateTaskRequest request = new UpdateTaskRequest();
            request.setTitle("Updated");
            request.setDescription("New description");
            request.setEstimatedDuration(90);
            request.setPriority(2);

            when(subTaskMapper.selectList(any())).thenReturn(Collections.emptyList());

            TaskDTO result = taskService.updateTask(1L, request, USER_ID);

            assertThat(result.getTitle()).isEqualTo("Updated");
        }

        @Test
        @DisplayName("should throw when not found")
        void notFound() {
            when(taskMapper.selectOne(any())).thenReturn(null);

            assertThatThrownBy(() -> taskService.updateTask(999L, new UpdateTaskRequest(), USER_ID))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("deleteTask")
    class DeleteTaskTests {

        @Test
        @DisplayName("should delete existing task")
        void delete() {
            Task existing = task(1L, "To Delete", 60, 1, "pending");
            when(taskMapper.selectOne(any())).thenReturn(existing);

            taskService.deleteTask(1L, USER_ID);

            verify(taskMapper).deleteById(1L);
        }

        @Test
        @DisplayName("should throw when not found")
        void notFound() {
            when(taskMapper.selectOne(any())).thenReturn(null);

            assertThatThrownBy(() -> taskService.deleteTask(999L, USER_ID))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("getAllTasks")
    class GetAllTasksTests {

        @Test
        @DisplayName("should return all tasks")
        void all() {
            when(taskMapper.selectList(any())).thenReturn(List.of(
                    task(1L, "Task 1", 60, 1, "pending"),
                    task(2L, "Task 2", 30, 2, "completed")));

            SubTask st = subTask(10L, 1L, "Sub A", 30, 1, "pending");
            when(subTaskMapper.selectList(any())).thenReturn(List.of(st));
            when(dependencyMapper.selectList(any())).thenReturn(Collections.emptyList());

            List<TaskDTO> result = taskService.getAllTasks(USER_ID);

            assertThat(result).hasSize(2);
        }

        @Test
        @DisplayName("should return empty list when no tasks")
        void empty() {
            when(taskMapper.selectList(any())).thenReturn(Collections.emptyList());

            List<TaskDTO> result = taskService.getAllTasks(USER_ID);

            assertThat(result).isEmpty();
        }
    }

    @Nested
    @DisplayName("getTaskById")
    class GetTaskByIdTests {

        @Test
        @DisplayName("should return task DTO")
        void found() {
            Task t = task(1L, "Detail", 60, 1, "pending");
            when(taskMapper.selectOne(any())).thenReturn(t);

            SubTask st = subTask(10L, 1L, "Sub", 30, 1, "pending");
            when(subTaskMapper.selectList(any())).thenReturn(List.of(st));
            when(dependencyMapper.selectList(any())).thenReturn(Collections.emptyList());

            TaskDTO result = taskService.getTaskById(1L, USER_ID);

            assertThat(result.getTitle()).isEqualTo("Detail");
            assertThat(result.getSubTasks()).hasSize(1);
        }

        @Test
        @DisplayName("should throw when not found")
        void notFound() {
            when(taskMapper.selectOne(any())).thenReturn(null);

            assertThatThrownBy(() -> taskService.getTaskById(999L, USER_ID))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }
}
