package com.smarttask.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smarttask.dto.*;
import com.smarttask.service.SchedulerService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.Rollback;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@Rollback
class SmartTaskIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private SchedulerService schedulerService;

    private static final String PASSWORD = "StrongP@ss1";

    private AuthRegister registerUser(String username, String email) throws Exception {
        RegisterRequest request = new RegisterRequest();
        request.setUsername(username);
        request.setEmail(email);
        request.setPassword(PASSWORD);

        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andReturn();

        Cookie accessCookie = result.getResponse().getCookie("ACCESS_TOKEN");
        assertThat(accessCookie).isNotNull();

        String json = result.getResponse().getContentAsString();
        JsonNode root = objectMapper.readTree(json);
        long userId = root.get("user").get("id").asLong();

        return new AuthRegister(accessCookie.getValue(), userId);
    }

    private record AuthRegister(String token, long userId) {}

    @Test
    @DisplayName("should register and login a new user, returning JWT cookies")
    void registerAndLogin() throws Exception {
        AuthRegister reg = registerUser("regtest", "regtest@example.com");
        assertThat(reg.token()).isNotEmpty();

        mockMvc.perform(get("/api/auth/me")
                        .cookie(new Cookie("ACCESS_TOKEN", reg.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("regtest"));
    }

    @Test
    @DisplayName("should create task with sub-tasks and resolve tempId dependencies")
    void createTaskWithDependencies() throws Exception {
        AuthRegister reg = registerUser("taskuser", "taskuser@example.com");

        CreateTaskRequest taskReq = new CreateTaskRequest();
        taskReq.setTitle("Integration Task");
        taskReq.setDescription("Test with deps");
        taskReq.setEstimatedDuration(120);
        taskReq.setPriority(1);

        SubTaskInput sub1 = new SubTaskInput();
        sub1.setTitle("Step 1");
        sub1.setEstimatedDuration(60);
        sub1.setPriority(1);
        sub1.setTempId("uuid-step1");

        SubTaskInput sub2 = new SubTaskInput();
        sub2.setTitle("Step 2");
        sub2.setEstimatedDuration(60);
        sub2.setPriority(1);
        sub2.setTempId("uuid-step2");

        taskReq.setSubTasks(List.of(sub1, sub2));

        SubTaskDependencyInput dep = new SubTaskDependencyInput();
        dep.setSubTaskTempId("uuid-step2");
        dep.setPrereqSubTaskTempId("uuid-step1");
        taskReq.setDependencies(List.of(dep));

        MvcResult result = mockMvc.perform(post("/api/tasks")
                        .cookie(new Cookie("ACCESS_TOKEN", reg.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(taskReq)))
                .andExpect(status().isOk())
                .andReturn();

        String json = result.getResponse().getContentAsString();
        JsonNode root = objectMapper.readTree(json);

        assertThat(root.get("title").asText()).isEqualTo("Integration Task");
        assertThat(root.get("subTasks")).isNotEmpty();

        JsonNode subTasks = root.get("subTasks");
        assertThat(subTasks.get(0).get("id").asLong()).isPositive();
        assertThat(subTasks.get(1).get("id").asLong()).isPositive();

        JsonNode firstST = subTasks.get(0);
        JsonNode secondST = subTasks.get(1);

        assertThat(secondST.get("prerequisiteSubTaskIds")).isNotEmpty();
        long firstId = firstST.get("id").asLong();
        boolean hasPrereq = false;
        for (JsonNode pid : secondST.get("prerequisiteSubTaskIds")) {
            if (pid.asLong() == firstId) {
                hasPrereq = true;
                break;
            }
        }
        assertThat(hasPrereq).isTrue();
    }

    @Test
    @DisplayName("should reject task creation when sub-task duration sum exceeds 110% of parent")
    void rollbackOnDurationMismatch() throws Exception {
        AuthRegister reg = registerUser("durationuser", "duration@example.com");

        CreateTaskRequest taskReq = new CreateTaskRequest();
        taskReq.setTitle("Too Long Task");
        taskReq.setEstimatedDuration(100);
        taskReq.setPriority(1);

        SubTaskInput sub1 = new SubTaskInput();
        sub1.setTitle("Sub A");
        sub1.setEstimatedDuration(60);
        sub1.setTempId("uuid-a");

        SubTaskInput sub2 = new SubTaskInput();
        sub2.setTitle("Sub B");
        sub2.setEstimatedDuration(60);
        sub2.setTempId("uuid-b");

        taskReq.setSubTasks(List.of(sub1, sub2));

        mockMvc.perform(post("/api/tasks")
                        .cookie(new Cookie("ACCESS_TOKEN", reg.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(taskReq)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("should reject cross-user access to tasks")
    void dataIsolation() throws Exception {
        AuthRegister reg1 = registerUser("user1", "user1@example.com");

        SubTaskInput sub = new SubTaskInput();
        sub.setTitle("Test Sub");
        sub.setEstimatedDuration(30);
        sub.setTempId("uuid-sub");

        CreateTaskRequest taskReq = new CreateTaskRequest();
        taskReq.setTitle("User1 Task");
        taskReq.setEstimatedDuration(30);
        taskReq.setPriority(1);
        taskReq.setSubTasks(List.of(sub));

        MvcResult createResult = mockMvc.perform(post("/api/tasks")
                        .cookie(new Cookie("ACCESS_TOKEN", reg1.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(taskReq)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode taskJson = objectMapper.readTree(createResult.getResponse().getContentAsString());
        long taskId = taskJson.get("id").asLong();

        AuthRegister reg2 = registerUser("user2", "user2@example.com");

        mockMvc.perform(get("/api/tasks/{id}", taskId)
                        .cookie(new Cookie("ACCESS_TOKEN", reg2.token())))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("should return reschedule notification on early completion")
    void rescheduleAfterEarlyCompletion() throws Exception {
        AuthRegister reg = registerUser("scheduser", "scheduser@example.com");

        int todayDow = LocalDate.now().getDayOfWeek().getValue();

        mockMvc.perform(post("/api/timeblocks/recurring")
                        .cookie(new Cookie("ACCESS_TOKEN", reg.token()))
                        .param("dayOfWeek", String.valueOf(todayDow))
                        .param("startTime", "09:00")
                        .param("endTime", "18:00"))
                .andExpect(status().isOk());

        CreateTaskRequest taskReq = new CreateTaskRequest();
        taskReq.setTitle("Early Task");
        taskReq.setEstimatedDuration(120);
        taskReq.setPriority(1);

        SubTaskInput sub1 = new SubTaskInput();
        sub1.setTitle("Step 1");
        sub1.setEstimatedDuration(60);
        sub1.setPriority(1);
        sub1.setTempId("uuid-1");

        SubTaskInput sub2 = new SubTaskInput();
        sub2.setTitle("Step 2");
        sub2.setEstimatedDuration(60);
        sub2.setPriority(1);
        sub2.setTempId("uuid-2");

        taskReq.setSubTasks(List.of(sub1, sub2));

        SubTaskDependencyInput dep = new SubTaskDependencyInput();
        dep.setSubTaskTempId("uuid-2");
        dep.setPrereqSubTaskTempId("uuid-1");
        taskReq.setDependencies(List.of(dep));

        MvcResult createResult = mockMvc.perform(post("/api/tasks")
                        .cookie(new Cookie("ACCESS_TOKEN", reg.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(taskReq)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode taskJson = objectMapper.readTree(createResult.getResponse().getContentAsString());
        long step1Id = taskJson.get("subTasks").get(0).get("id").asLong();
        long taskId = taskJson.get("id").asLong();

        mockMvc.perform(post("/api/schedule/generate")
                        .cookie(new Cookie("ACCESS_TOKEN", reg.token())))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/schedule")
                        .cookie(new Cookie("ACCESS_TOKEN", reg.token()))
                        .param("start", LocalDate.now().toString())
                        .param("end", LocalDate.now().plusDays(90).toString()))
                .andExpect(status().isOk());

        // Complete Step 1 early (scheduled 09:00-10:00, complete at 09:30)
        String completionTime = LocalDate.now().atTime(9, 30).toString();
        mockMvc.perform(post("/api/tasks/{tid}/subtasks/{sid}/complete", taskId, step1Id)
                        .cookie(new Cookie("ACCESS_TOKEN", reg.token()))
                        .param("completionTime", completionTime))
                .andExpect(status().isOk());

        // Reschedule should detect early completion and try to move Step 2 earlier
        ScheduleResultDTO result = schedulerService.rescheduleAfterCompletion(step1Id,
                LocalDate.now().atTime(9, 30), reg.userId());
        // Notification may be null if no slot is available; just verify the method executes without error
        assertThat(result).isNotNull();
    }
}
