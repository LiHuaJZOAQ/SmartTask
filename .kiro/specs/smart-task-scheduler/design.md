# Design Document

## Overview

The Smart Task Scheduling System is a full-stack web application that enables users to organize daily tasks based on dependency relationships and available time slots. The system provides intelligent scheduling by analyzing task prerequisites and user-defined free time blocks, then automatically arranging tasks in an optimal sequence respecting dependencies and priorities. Users can visualize their scheduled tasks through weekly and monthly calendar views.

### Key Features

| Feature | Description |
|---------|-------------|
| Task Management | Create, manage, and track tasks with dependencies, priorities, and status |
| Time Block Management | Define recurring and one-time available time slots for scheduling |
| Automatic Scheduling | Algorithm that arranges tasks respecting dependencies, priorities, and availability |
| Week View | 7-day calendar visualization with 30-minute increments |
| Month View | Monthly calendar grid with task counts and navigation |
| Rescheduling | Automatic rescheduling when tasks complete early or time blocks change |
| Data Persistence | Reliable storage with transactional integrity |

### System Constraints

| Constraint | Limit |
|------------|-------|
| Schedule generation response time | < 2 seconds |
| Max tasks per user | 100 (without performance degradation) |
| Task title | Max 200 characters |
| Task description | Max 2000 characters |
| Task duration | 1-480 minutes |
| Task priority | 1-5 (1 is highest) |
| Time block duration | 15-1440 minutes |
| Week view navigation | ±52 weeks from current week |
| Data save latency | < 5 seconds |

### Project Structure

The project repository must follow the strict directory naming convention below:

| Directory | Purpose | Constraint |
|-----------|---------|------------|
| `server` | Backend Spring Boot application | **MUST** use this exact name; alternatives like `backend`, `api`, or `server-app` are prohibited |
| `client` | Frontend Vue.js application | **MUST** use this exact name; alternatives like `frontend`, `web`, or `ui` are prohibited |

```
SmartTask/
├── server/                    # Backend project (fixed name)
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/
│   │   │   │   └── com/smarttask/
│   │   │   │       ├── controller/
│   │   │   │       ├── service/
│   │   │   │       ├── mapper/
│   │   │   │       ├── entity/
│   │   │   │       ├── dto/
│   │   │   │       └── SmarttaskApplication.java
│   │   │   └── resources/
│   │   │       ├── application.yml
│   │   │       └── mapper/
│   │   └── test/
│   └── pom.xml
│
├── client/                    # Frontend project (fixed name)
│   ├── src/
│   │   ├── components/
│   │   ├── views/
│   │   ├── services/
│   │   ├── router/
│   │   └── App.vue
│   ├── package.json
│   └── vite.config.js
│
└── README.md
```

---

## Architecture

### High-Level Architecture

```
┌─────────────────────────────────────────────────────────────────────────┐
│                           Client (Browser)                              │
│  ┌───────────────────────────────────────────────────────────────────┐  │
│  │                         Vue.js Frontend                           │  │
│  │  ┌────────────┐ ┌────────────┐ ┌────────────┐ ┌────────────┐     │  │
│  │  │ Week View  │ │ Month View │ │ Task Mgmt  │ │ Time Block │     │  │
│  │  │ Component  │ │ Component  │ │ Component  │ │ Component  │     │  │
│  │  └────────────┘ └────────────┘ └────────────┘ └────────────┘     │  │
│  └───────────────────────────┬───────────────────────────────────────┘  │
│                              │ Axios HTTP/JSON                          │
└──────────────────────────────┼──────────────────────────────────────────┘
                               │
┌──────────────────────────────┼──────────────────────────────────────────┐
│  ┌───────────────────────────▼───────────────────────────────────────┐  │
│  │                    Spring Boot Backend                            │  │
│  │                                                                   │  │
│  │  ┌─────────────────────────────────────────────────────────────┐  │  │
│  │  │                    Controller Layer                         │  │  │
│  │  │  TaskController │ TimeBlockController │ ScheduleController  │  │  │
│  │  └───────────────────────────┬─────────────────────────────────┘  │  │
│  │                              │                                    │  │
│  │  ┌───────────────────────────▼─────────────────────────────────┐  │  │
│  │  │                    Service Layer                            │  │  │
│  │  │  TaskService │ TimeBlockService │ SchedulerService         │  │  │
│  │  └───────────────────────────┬─────────────────────────────────┘  │  │
│  │                              │                                    │  │
│  │  ┌───────────────────────────▼─────────────────────────────────┐  │  │
│  │  │                    Mapper Layer                             │  │  │
│  │  │  TaskMapper │ TimeBlockMapper │ ScheduledTaskMapper        │  │  │
│  │  └───────────────────────────┬─────────────────────────────────┘  │  │
│  └──────────────────────────────┼────────────────────────────────────┘  │
│                                 │ MyBatis-Plus                          │
└─────────────────────────────────┼───────────────────────────────────────┘
                                  │
┌─────────────────────────────────▼───────────────────────────────────────┐
│                           MySQL Database                                │
│  ┌──────────┐ ┌────────────┐ ┌──────────────┐ ┌─────────────────────┐  │
│  │  tasks   │ │ time_blocks│ │scheduled_tasks│ │ task_dependencies   │  │
│  └──────────┘ └────────────┘ └──────────────┘ └─────────────────────┘  │
└─────────────────────────────────────────────────────────────────────────┘
```

### Technology Stack

| Layer | Technology |
|-------|------------|
| Frontend | Vue 3 with Composition API, Vue Router, Axios |
| Backend | Spring Boot 3.x, MyBatis-Plus 3.5.x, Spring Web |
| Database | MySQL 8.0+ |
| Build Tools | Maven (backend), Vite/NPM (frontend) |

### Design Patterns

- **Controller-Service-Mapper Pattern**: Separation of concerns using MyBatis-Plus recommended three-layer architecture
- **DTO Pattern**: Data transfer objects for API contracts
- **Topological Sort**: For dependency-based task ordering
- **Observer Pattern**: For triggering rescheduling on state changes
- **Transaction Script**: For complex scheduling operations

---

## Components and Interfaces

### Frontend Components

#### TaskManager Component

```typescript
interface TaskManager {
  createTask(request: CreateTaskRequest): Promise<TaskDTO>;
  updateTask(taskId: number, request: UpdateTaskRequest): Promise<TaskDTO>;
  deleteTask(taskId: number): Promise<void>;
  getTasks(): Promise<TaskDTO[]>;
  markTaskCompleted(taskId: number, completionTime: string): Promise<TaskDTO>;
  markTaskIncomplete(taskId: number): Promise<TaskDTO>;
  addDependency(taskId: number, prerequisiteId: number): Promise<void>;
  removeDependency(taskId: number, prerequisiteId: number): Promise<void>;
}

interface CreateTaskRequest {
  title: string;        // max 200 chars
  description: string;  // max 2000 chars
  estimatedDuration: number; // 1-480 minutes
  priority: number;     // 1-5
  prerequisiteIds?: number[];
}

interface UpdateTaskRequest {
  title?: string;
  description?: string;
  estimatedDuration?: number;
  priority?: number;
}

interface TaskDTO {
  id: number;
  title: string;
  description: string;
  estimatedDuration: number;
  priority: number;
  status: 'pending' | 'in-progress' | 'completed';
  prerequisiteIds: number[];
  dependentIds: number[];
  createdAt: string;
  updatedAt: string;
}
```

#### TimeBlockManager Component

```typescript
interface TimeBlockManager {
  createRecurringTimeBlock(request: RecurringTimeBlockRequest): Promise<TimeBlockDTO>;
  createOneTimeTimeBlock(request: OneTimeTimeBlockRequest): Promise<TimeBlockDTO>;
  updateTimeBlock(timeBlockId: number, request: UpdateTimeBlockRequest): Promise<TimeBlockDTO>;
  deleteTimeBlock(timeBlockId: number): Promise<void>;
  getTimeBlocks(): Promise<TimeBlockDTO[]>;
  getWeeklyOverview(weekStart: string): Promise<TimeBlockDTO[]>;
}

interface RecurringTimeBlockRequest {
  dayOfWeek: number;    // 0=Sunday, 6=Saturday
  startTime: string;    // HH:mm format
  endTime: string;      // HH:mm format
}

interface OneTimeTimeBlockRequest {
  date: string;         // YYYY-MM-DD format
  startTime: string;    // HH:mm format
  endTime: string;      // HH:mm format
}

interface UpdateTimeBlockRequest {
  startTime?: string;
  endTime?: string;
  dayOfWeek?: number;
  date?: string;
}

interface TimeBlockDTO {
  id: number;
  type: 'recurring' | 'one-time';
  dayOfWeek?: number;
  date?: string;
  startTime: string;
  endTime: string;
  duration: number;     // in minutes
  createdAt: string;
}
```

#### WeekView Component

```typescript
interface WeekView {
  render(weekStart: Date): Promise<void>;
  navigateToWeek(offset: number): Promise<void>;  // offset in weeks, range [-52, 52]
  getScheduledTasks(weekStart: string, weekEnd: string): Promise<ScheduledTaskDTO[]>;
  highlightCurrentDay(): void;
  showCurrentTimeIndicator(): void;
}

// Display properties:
// - 7-day calendar starting Sunday
// - Time slots: 30-min increments from 00:00 to 23:30
// - Task blocks show: title, duration, dependency status
// - Dependency status: "blocked" or "ready"
// - Current day: distinct background color on entire column
// - Current time: vertical line indicator
// - Time blocks: shaded regions with light background
```

#### MonthView Component

```typescript
interface MonthView {
  render(month: number, year: number): Promise<void>;
  navigateToMonth(offset: number): Promise<void>;  // offset in months
  getTaskCounts(month: number, year: number): Promise<Map<string, number>>;
  showDayDetails(date: string): Promise<TaskDetailDTO[]>;
}

interface TaskDetailDTO {
  id: number;
  title: string;
  scheduledTime: string;
  duration: number;
  status: 'pending' | 'in-progress' | 'completed';
}

// Display properties:
// - Grid: 7 columns (days), 5-6 rows (weeks)
// - Shows all days of selected month + padding days
// - Task count badges: numeric up to 99, "99+" for higher
// - Max 3 task titles per cell, ordered by priority
// - Click day: modal/side panel with detailed task list
// - Days with tasks: highlighted with visual indicator
```

### Backend Services

#### TaskService

```java
public interface TaskService {
    TaskDTO createTask(CreateTaskRequest request, Long userId);
    TaskDTO updateTask(Long taskId, UpdateTaskRequest request, Long userId);
    void deleteTask(Long taskId, Long userId);
    List<TaskDTO> getAllTasks(Long userId);
    TaskDTO getTaskById(Long taskId, Long userId);
    TaskDTO markCompleted(Long taskId, LocalDateTime completionTime, Long userId);
    TaskDTO markIncomplete(Long taskId, Long userId);
    void addDependency(Long taskId, Long prerequisiteId, Long userId);
    void removeDependency(Long taskId, Long prerequisiteId, Long userId);
    void validateNoCircularDependencies(Long taskId, Long prerequisiteId);
}
```

#### TimeBlockService

```java
public interface TimeBlockService {
    TimeBlockDTO createRecurringTimeBlock(RecurringTimeBlockRequest request, Long userId);
    TimeBlockDTO createOneTimeTimeBlock(OneTimeTimeBlockRequest request, Long userId);
    TimeBlockDTO updateTimeBlock(Long timeBlockId, UpdateTimeBlockRequest request, Long userId);
    void deleteTimeBlock(Long timeBlockId, Long userId);
    List<TimeBlockDTO> getAllTimeBlocks(Long userId);
    List<TimeBlockDTO> getWeeklyOverview(LocalDate weekStart, Long userId);
    boolean hasOverlap(TimeBlockRequest request, Long userId);
    void validateTimeBlock(TimeBlockRequest request);
}
```

#### SchedulerService

```java
public interface SchedulerService {
    ScheduleResult generateSchedule(Long userId);
    ScheduleResult rescheduleAfterCompletion(Long taskId, LocalDateTime completionTime, Long userId);
    ScheduleResult rescheduleAfterTimeBlockChange(Long userId);
    List<ScheduledTaskDTO> getScheduledTasks(LocalDate start, LocalDate end, Long userId);
    List<String> getUnschedulableTasks(Long userId);
}

public class ScheduleResult {
    private List<ScheduledTaskDTO> scheduledTasks;
    private List<String> unschedulableTaskNames;
    private boolean rescheduled;
    private String notificationMessage;
}
```

### REST API Endpoints

#### Task Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/tasks` | Create a new task |
| PUT | `/api/tasks/{id}` | Update an existing task |
| DELETE | `/api/tasks/{id}` | Delete a task |
| GET | `/api/tasks` | Get all tasks for user |
| GET | `/api/tasks/{id}` | Get task by ID |
| POST | `/api/tasks/{id}/complete` | Mark task as completed |
| POST | `/api/tasks/{id}/incomplete` | Revert task to incomplete |
| POST | `/api/tasks/{id}/dependencies/{prerequisiteId}` | Add dependency |
| DELETE | `/api/tasks/{id}/dependencies/{prerequisiteId}` | Remove dependency |

#### Time Block Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/timeblocks/recurring` | Create recurring time block |
| POST | `/api/timeblocks/onetime` | Create one-time time block |
| PUT | `/api/timeblocks/{id}` | Update time block |
| DELETE | `/api/timeblocks/{id}` | Delete time block |
| GET | `/api/timeblocks` | Get all time blocks |
| GET | `/api/timeblocks/weekly?weekStart={date}` | Get weekly overview |

#### Schedule Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/schedule/generate` | Generate schedule |
| GET | `/api/schedule?start={date}&end={date}` | Get scheduled tasks in range |
| GET | `/api/schedule/unschedulable` | Get unschedulable tasks |

---

## Data Models

### Entity-Relationship Diagram

```
┌─────────────────┐       ┌──────────────────────┐       ┌─────────────────┐
│     users       │       │      tasks           │       │ task_dependencies│
├─────────────────┤       ├──────────────────────┤       ├─────────────────┤
│ id (PK)         │1    *│ id (PK)              │       │ id (PK)         │
│ username        │◄─────┤ user_id (FK)         │    *  │ task_id (FK)    │
│ email           │       │ title                │──────►│ prerequisite_id │
│ created_at      │       │ description          │   1   │ created_at      │
│ updated_at      │       │ estimated_duration   │       └─────────────────┘
└─────────────────┘       │ priority             │
                          │ status               │
                          │ created_at           │       ┌─────────────────┐
                          │ updated_at           │       │ scheduled_tasks │
                          │ completed_at         │       ├─────────────────┤
                          └──────────┬───────────┘       │ id (PK)         │
                                     │1                  │ task_id (FK)    │
                                     │                   │ scheduled_date  │
                                     │*                  │ start_time      │
                          ┌──────────▼───────────┐       │ end_time        │
                          │   time_blocks        │       │ duration        │
                          ├──────────────────────┤       │ created_at      │
                          │ id (PK)              │       │ updated_at      │
                          │ user_id (FK)         │       └─────────────────┘
                          │ type                 │
                          │ day_of_week          │
                          │ date                 │
                          │ start_time           │
                          │ end_time             │
                          │ created_at           │
                          └──────────────────────┘
```

### Database Schema

```sql
-- Users table
CREATE TABLE users (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(100) NOT NULL UNIQUE,
    email VARCHAR(255) NOT NULL UNIQUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_username (username)
);

-- Tasks table
CREATE TABLE tasks (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    description VARCHAR(2000),
    estimated_duration INT NOT NULL CHECK (estimated_duration BETWEEN 1 AND 480),
    priority INT NOT NULL CHECK (priority BETWEEN 1 AND 5),
    status ENUM('pending', 'in-progress', 'completed') NOT NULL DEFAULT 'pending',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    completed_at TIMESTAMP NULL,
    PRIMARY KEY (id),
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_user_id (user_id),
    INDEX idx_task_status (status),
    INDEX idx_priority (priority)
);

-- Task dependencies table
CREATE TABLE task_dependencies (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    task_id BIGINT NOT NULL,
    prerequisite_id BIGINT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    FOREIGN KEY (task_id) REFERENCES tasks(id) ON DELETE CASCADE,
    FOREIGN KEY (prerequisite_id) REFERENCES tasks(id) ON DELETE CASCADE,
    UNIQUE KEY uk_task_prerequisite (task_id, prerequisite_id),
    CHECK (task_id != prerequisite_id),
    INDEX idx_task_id (task_id),
    INDEX idx_prerequisite_id (prerequisite_id)
);

-- Time blocks table
CREATE TABLE time_blocks (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    type ENUM('recurring', 'one-time') NOT NULL,
    day_of_week TINYINT NULL CHECK (day_of_week BETWEEN 0 AND 6),
    date DATE NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_user_id (user_id),
    INDEX idx_day_of_week (day_of_week),
    INDEX idx_date (date),
    CONSTRAINT chk_time_block_type CHECK (
        (type = 'recurring' AND day_of_week IS NOT NULL AND date IS NULL) OR
        (type = 'one-time' AND day_of_week IS NULL AND date IS NOT NULL)
    ),
    CONSTRAINT chk_duration CHECK (TIMESTAMPDIFF(MINUTE, start_time, end_time) BETWEEN 15 AND 1440)
);

-- Scheduled tasks table
CREATE TABLE scheduled_tasks (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    task_id BIGINT NOT NULL,
    scheduled_date DATE NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    duration INT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    FOREIGN KEY (task_id) REFERENCES tasks(id) ON DELETE CASCADE,
    UNIQUE KEY uk_task_schedule (task_id),
    INDEX idx_task_id (task_id),
    INDEX idx_scheduled_date (scheduled_date),
    INDEX idx_user_scheduled_date (scheduled_date)
);
```

### DTO Definitions

```java
// Task DTOs
public record TaskDTO(
    Long id,
    String title,
    String description,
    Integer estimatedDuration,
    Integer priority,
    TaskStatus status,
    List<Long> prerequisiteIds,
    List<Long> dependentIds,
    LocalDateTime createdAt,
    LocalDateTime updatedAt,
    LocalDateTime completedAt
) {}

public record CreateTaskRequest(
    @NotBlank @Size(max = 200) String title,
    @Size(max = 2000) String description,
    @Min(1) @Max(480) Integer estimatedDuration,
    @Min(1) @Max(5) Integer priority,
    List<Long> prerequisiteIds
) {}

public record UpdateTaskRequest(
    @Size(max = 200) String title,
    @Size(max = 2000) String description,
    @Min(1) @Max(480) Integer estimatedDuration,
    @Min(1) @Max(5) Integer priority
) {}

// Time Block DTOs
public record TimeBlockDTO(
    Long id,
    TimeBlockType type,
    Integer dayOfWeek,
    LocalDate date,
    LocalTime startTime,
    LocalTime endTime,
    Integer duration,
    LocalDateTime createdAt
) {}

public record RecurringTimeBlockRequest(
    @Min(0) @Max(6) Integer dayOfWeek,
    @NotNull LocalTime startTime,
    @NotNull LocalTime endTime
) {}

public record OneTimeTimeBlockRequest(
    @NotNull LocalDate date,
    @NotNull LocalTime startTime,
    @NotNull LocalTime endTime
) {}

// Scheduled Task DTOs
public record ScheduledTaskDTO(
    Long id,
    Long taskId,
    String taskTitle,
    LocalDate scheduledDate,
    LocalTime startTime,
    LocalTime endTime,
    Integer duration,
    TaskStatus status,
    String dependencyStatus  // "blocked" or "ready"
) {}

public record ScheduleResultDTO(
    List<ScheduledTaskDTO> scheduledTasks,
    List<String> unschedulableTaskNames,
    Boolean rescheduled,
    String notificationMessage
) {}
```

---

## Correctness Properties

### Property 1: No Circular Dependencies
The task dependency graph must be a Directed Acyclic Graph (DAG). A task cannot directly or indirectly depend on itself. This is enforced by performing cycle detection using Depth-First Search (DFS) whenever a new dependency is added. If adding a dependency would create a cycle, the operation is rejected with a `CIRCULAR_DEPENDENCY` error.

### Property 2: Topological Order Scheduling
Tasks must be scheduled in a valid topological order that respects all dependency relationships. A task can only be scheduled after all its prerequisite tasks have been scheduled to complete. The scheduler uses Kahn's algorithm to produce a topological sort of tasks before assignment.

### Property 3: Prerequisite Completion Before Start
A task cannot start before all its prerequisite tasks are completed. During scheduling, the start time of a task must be greater than or equal to the maximum end time of all its prerequisites. During status updates, a task cannot be marked as in-progress or completed unless all prerequisites are completed.

### Property 4: Status Propagation on Completion
When a task is marked as completed, all dependent tasks that have all their prerequisites completed must automatically transition from `pending` to `in-progress`. This propagation is triggered synchronously within the same transaction as the completion update.

### Property 5: Duration Fit Constraint
Each scheduled task must fit within its assigned time slot(s). The total duration of assigned slots must be greater than or equal to the task's estimated duration. If a single slot is insufficient, the task may be split across multiple slots only if the combined duration satisfies the requirement.

### Property 6: Consecutive Slot Splitting
When a task is split across multiple time slots, those slots must be consecutive with no gaps. Consecutive is defined as: the end time of slot N equals the start time of slot N+1. Non-consecutive slots cannot be used for the same task instance.

### Property 7: Priority Respect
When multiple tasks are ready to be scheduled (all prerequisites satisfied), tasks with higher priority must be scheduled before tasks with lower priority. Priority is numeric where lower values indicate higher priority (1 is highest). The scheduler sorts ready tasks by priority before assignment.

### Property 8: Earliest Available Slot Assignment
Tasks must be assigned to the earliest available time slot(s) that can accommodate them. The scheduler uses a greedy approach, iterating through time slots in chronological order and assigning tasks as soon as valid slots are found.

### Property 9: Time Block Non-Overlap
Time blocks defined by a user for the same day must not overlap. Overlap is defined as: `new_start < existing_end AND new_end > existing_start`. Adjacent blocks (where `new_start == existing_end`) are allowed. Overlapping block creation is rejected with a `TIME_BLOCK_OVERLAP` error.

### Property 10: Valid Time Block Duration
All time blocks must have a duration between 15 and 1440 minutes. Additionally, the start time must be strictly before the end time. These constraints are validated on creation and update operations.

### Property 11: Rescheduling on Early Completion
When a task is completed before its originally scheduled end time, the scheduler must attempt to reschedule pending dependent tasks to earlier available slots starting at or after the actual completion time. If no earlier slots exist, the original schedule is maintained and the user is notified.

### Property 12: Status Reversion Propagation
When a task is reverted from `completed` to `pending`, all dependent tasks that have no other pending prerequisites must also be reverted to `pending`. This ensures the dependency graph state remains consistent.

---

## Error Handling

### Validation Errors

| Error Code | Condition | HTTP Status | Message |
|------------|-----------|-------------|---------|
| `TASK_TITLE_TOO_LONG` | Title > 200 chars | 400 | "Task title must not exceed 200 characters" |
| `TASK_DESCRIPTION_TOO_LONG` | Description > 2000 chars | 400 | "Task description must not exceed 2000 characters" |
| `TASK_DURATION_INVALID` | Duration not in [1, 480] | 400 | "Task duration must be between 1 and 480 minutes" |
| `TASK_PRIORITY_INVALID` | Priority not in [1, 5] | 400 | "Task priority must be between 1 and 5" |
| `CIRCULAR_DEPENDENCY` | Adding dependency creates cycle | 400 | "Cannot add dependency: circular dependency detected" |
| `SELF_DEPENDENCY` | Task depends on itself | 400 | "Task cannot depend on itself" |
| `TIME_BLOCK_OVERLAP` | New block overlaps existing | 409 | "Time block overlaps with existing time block on this day" |
| `TIME_BLOCK_DURATION_INVALID` | Duration not in [15, 1440] | 400 | "Time block duration must be between 15 and 1440 minutes" |
| `TIME_BLOCK_START_AFTER_END` | Start >= End | 400 | "Start time must be before end time" |
| `TASK_NOT_FOUND` | Task ID doesn't exist | 404 | "Task not found" |
| `TIME_BLOCK_NOT_FOUND` | Time block ID doesn't exist | 404 | "Time block not found" |
| `UNAUTHORIZED` | User doesn't own resource | 403 | "Access denied: resource belongs to another user" |

### Global Exception Handler

```java
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ValidationException.class)
    public ResponseEntity<ErrorResponse> handleValidation(ValidationException ex) {
        return ResponseEntity.badRequest().body(
            new ErrorResponse(ex.getErrorCode(), ex.getMessage())
        );
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(ResourceNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
            new ErrorResponse(ex.getErrorCode(), ex.getMessage())
        );
    }

    @ExceptionHandler(CircularDependencyException.class)
    public ResponseEntity<ErrorResponse> handleCircular(CircularDependencyException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
            new ErrorResponse("CIRCULAR_DEPENDENCY", ex.getMessage())
        );
    }

    @ExceptionHandler(TimeBlockOverlapException.class)
    public ResponseEntity<ErrorResponse> handleOverlap(TimeBlockOverlapException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(
            new ErrorResponse("TIME_BLOCK_OVERLAP", ex.getMessage())
        );
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<ErrorResponse> handleDatabase(DataAccessException ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
            new ErrorResponse("DATABASE_ERROR", "Database operation failed")
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGeneric(Exception ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
            new ErrorResponse("INTERNAL_ERROR", "An unexpected error occurred")
        );
    }
}

public record ErrorResponse(String errorCode, String message, LocalDateTime timestamp) {
    public ErrorResponse(String errorCode, String message) {
        this(errorCode, message, LocalDateTime.now());
    }
}
```

### Transaction Rollback

```java
@Service
@Transactional
public class TaskServiceImpl extends ServiceImpl<TaskMapper, Task> implements TaskService {

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TaskDTO markCompleted(Long taskId, LocalDateTime completionTime, Long userId) {
        try {
            Task task = baseMapper.findByIdAndUserId(taskId, userId);
            if (task == null) {
                throw new ResourceNotFoundException("TASK_NOT_FOUND");
            }
            
            task.setStatus(TaskStatus.COMPLETED);
            task.setCompletedAt(completionTime);
            baseMapper.updateById(task);
            
            // Update dependent tasks
            updateDependentTaskStatuses(task);
            
            // Trigger rescheduling
            schedulerService.rescheduleAfterCompletion(taskId, completionTime, userId);
            
            return toDTO(task);
        } catch (DataAccessException e) {
            throw new DatabaseException("Failed to update task", e);
        }
    }
}
```

### Frontend Error Display

```typescript
class ErrorHandler {
  static displayError(error: ApiError): void {
    const message = this.getErrorMessage(error);
    this.showNotification(message, 'error', 5000);
  }

  static getErrorMessage(error: ApiError): string {
    const errorMessages: Record<string, string> = {
      'TASK_TITLE_TOO_LONG': 'Task title must not exceed 200 characters',
      'CIRCULAR_DEPENDENCY': 'Cannot add dependency: this would create a circular dependency',
      'TIME_BLOCK_OVERLAP': 'This time block overlaps with an existing time block',
      // ... other mappings
    };
    return errorMessages[error.errorCode] || error.message || 'An error occurred';
  }

  static showNotification(message: string, type: 'success' | 'error' | 'warning', duration: number): void {
    // Display notification that remains visible for at least duration ms
  }
}
```

---

## Testing Strategy

### Test Pyramid

```
                    ┌─────────────────┐
                    │   E2E Tests     │  (10%)
                    │   (5-8 tests)   │
                    └────────┬────────┘
                             │
                    ┌────────▼────────┐
                    │ Integration     │  (20%)
                    │ Tests           │
                    │ (15-20 tests)   │
                    └────────┬────────┘
                             │
                    ┌────────▼────────┐
                    │   Unit Tests    │  (70%)
                    │  (80-100 tests) │
                    └─────────────────┘
```

### Unit Tests

#### SchedulerService Tests

```java
class SchedulerServiceTest {

    @Test
    void shouldScheduleTasksInTopologicalOrder() {
        // Given: Task B depends on Task A
        Task taskA = createTask("A", 60, 1);
        Task taskB = createTask("B", 60, 1);
        taskB.addPrerequisite(taskA);
        
        // When
        ScheduleResult result = scheduler.generateSchedule(List.of(taskA, taskB), timeBlocks);
        
        // Then: A scheduled before B
        assertThat(result.getScheduledTasks())
            .extracting(ScheduledTaskDTO::getTaskId)
            .containsExactly(taskA.getId(), taskB.getId());
    }

    @Test
    void shouldScheduleHigherPriorityTaskFirst() {
        // Given: Two ready tasks with different priorities
        Task task1 = createTask("Low", 60, 3);
        Task task2 = createTask("High", 60, 1);
        
        // When
        ScheduleResult result = scheduler.generateSchedule(List.of(task1, task2), timeBlocks);
        
        // Then: Higher priority (lower number) scheduled first
        assertThat(result.getScheduledTasks().get(0).getTaskTitle()).isEqualTo("High");
    }

    @Test
    void shouldSplitTaskAcrossConsecutiveSlots() {
        // Given: Task requires 120 min, two consecutive 60-min slots
        Task task = createTask("Long", 120, 1);
        List<TimeBlock> slots = List.of(
            createTimeBlock("09:00", "10:00"),
            createTimeBlock("10:00", "11:00")
        );
        
        // When
        ScheduleResult result = scheduler.generateSchedule(List.of(task), slots);
        
        // Then: Task split across both slots
        assertThat(result.getScheduledTasks()).hasSize(2);
        assertThat(result.getScheduledTasks().get(0).getEndTime())
            .isEqualTo(result.getScheduledTasks().get(1).getStartTime());
    }

    @Test
    void shouldNotSplitTaskAcrossNonConsecutiveSlots() {
        // Given: Task requires 120 min, two non-consecutive 60-min slots
        Task task = createTask("Long", 120, 1);
        List<TimeBlock> slots = List.of(
            createTimeBlock("09:00", "10:00"),
            createTimeBlock("10:30", "11:30")  // 30-min gap
        );
        
        // When
        ScheduleResult result = scheduler.generateSchedule(List.of(task), slots);
        
        // Then: Task unschedulable
        assertThat(result.getUnschedulableTaskNames()).contains("Long");
    }

    @Test
    void shouldDetectCircularDependency() {
        // Given: A -> B -> C -> A
        Task a = createTask("A", 60, 1);
        Task b = createTask("B", 60, 1);
        Task c = createTask("C", 60, 1);
        
        // When/Then
        assertThatThrownBy(() -> {
            dependencyValidator.addDependency(b, a);
            dependencyValidator.addDependency(c, b);
            dependencyValidator.addDependency(a, c);
        }).isInstanceOf(CircularDependencyException.class);
    }
}
```

#### TimeBlockService Tests

```java
class TimeBlockServiceTest {

    @Test
    void shouldRejectOverlappingTimeBlock() {
        // Given: Existing block 9:00-12:00
        createTimeBlock("Monday", "09:00", "12:00");
        
        // When/Then: Overlapping block 10:00-11:00 rejected
        assertThatThrownBy(() -> 
            createTimeBlock("Monday", "10:00", "11:00")
        ).isInstanceOf(TimeBlockOverlapException.class);
    }

    @Test
    void shouldAcceptAdjacentTimeBlock() {
        // Given: Existing block 9:00-12:00
        createTimeBlock("Monday", "09:00", "12:00");
        
        // When: Adjacent block 12:00-14:00
        TimeBlockDTO result = createTimeBlock("Monday", "12:00", "14:00");
        
        // Then: Accepted (no overlap)
        assertThat(result).isNotNull();
    }

    @Test
    void shouldValidateDurationRange() {
        assertThatThrownBy(() -> createTimeBlock("Monday", "09:00", "09:10"))
            .isInstanceOf(ValidationException.class)
            .hasMessageContaining("15");
        
        assertThatThrownBy(() -> createTimeBlock("Monday", "09:00", "09:00"))
            .isInstanceOf(ValidationException.class)
            .hasMessageContaining("before end");
    }
}
```

### Integration Tests

```java
@SpringBootTest
@AutoConfigureTestDatabase(replace = Replace.NONE)
@Transactional
class TaskIntegrationTest {

    @Autowired
    private TaskController taskController;

    @Autowired
    private TaskMapper taskMapper;

    @Test
    void shouldCreateTaskWithDependencies() {
        // Given
        CreateTaskRequest req1 = new CreateTaskRequest("Task 1", "Desc", 60, 1, null);
        TaskDTO task1 = taskController.createTask(req1, 1L);

        // When
        CreateTaskRequest req2 = new CreateTaskRequest(
            "Task 2", "Desc", 60, 2, List.of(task1.id())
        );
        TaskDTO task2 = taskController.createTask(req2, 1L);

        // Then
        assertThat(task2.prerequisiteIds()).contains(task1.id());
        assertThat(taskMapper.selectById(task2.id()).getPrerequisites())
            .hasSize(1);
    }

    @Test
    void shouldUpdateDependentStatusOnCompletion() {
        // Given: Task B depends on Task A
        TaskDTO taskA = createTask("A", 60, 1, null);
        TaskDTO taskB = createTask("B", 60, 1, List.of(taskA.id()));

        // When: Complete Task A
        taskController.markCompleted(taskA.id(), LocalDateTime.now(), 1L);

        // Then: Task B becomes in-progress
        TaskDTO updatedB = taskController.getTaskById(taskB.id(), 1L);
        assertThat(updatedB.status()).isEqualTo(TaskStatus.IN_PROGRESS);
    }

    @Test
    void shouldRollbackOnTransactionFailure() {
        // Test transaction rollback scenario
    }
}
```

### E2E Tests

```typescript
describe('Smart Task Scheduling E2E', () => {
  beforeEach(async () => {
    await resetDatabase();
    await loginAsTestUser();
  });

  test('Complete task flow with scheduling', async () => {
    // Create tasks with dependencies
    await createTask({ title: 'Setup', duration: 30, priority: 1 });
    await createTask({ title: 'Development', duration: 120, priority: 2, prerequisites: ['Setup'] });
    await createTask({ title: 'Testing', duration: 60, priority: 2, prerequisites: ['Development'] });

    // Create time blocks
    await createTimeBlock({ day: 'Monday', start: '09:00', end: '12:00' });
    await createTimeBlock({ day: 'Monday', start: '13:00', end: '17:00' });

    // Generate schedule
    await clickGenerateSchedule();

    // Verify schedule
    await expectTaskScheduled('Setup', 'Monday 09:00');
    await expectTaskScheduled('Development', 'Monday 09:30');
    await expectTaskScheduled('Testing', 'Monday 11:30');

    // Complete first task
    await markTaskComplete('Setup');

    // Verify rescheduling notification
    await expectNotificationVisible('Tasks rescheduled', 5000);
  });

  test('Week view navigation and display', async () => {
    // Navigate weeks
    await clickNextWeek();
    await expectWeekRange('2026-06-08', '2026-06-14');
    
    await clickPreviousWeek();
    await expectWeekRange('2026-06-01', '2026-06-07');

    // Verify navigation limits
    await navigateWeeks(-53);
    await expectNavigationDisabled('previous');
  });

  test('Month view task count and details', async () => {
    // Create multiple tasks on same day
    for (let i = 0; i < 5; i++) {
      await createTask({ title: `Task ${i}`, duration: 30, priority: i + 1 });
    }

    // Verify task count badge
    await expectTaskCountBadge('2026-06-01', '5');

    // Click day for details
    await clickDay('2026-06-01');
    await expectModalVisible();
    await expectTaskListInModal(5);
  });
});
```

### Performance Tests

```java
class PerformanceTest {

    @Test
    void shouldGenerateScheduleWithinTimeLimit() {
        // Given: 100 tasks with various dependencies
        List<Task> tasks = createTasks(100);
        List<TimeBlock> timeBlocks = createTimeBlocks(20);

        // When
        long start = System.currentTimeMillis();
        ScheduleResult result = scheduler.generateSchedule(tasks, timeBlocks);
        long duration = System.currentTimeMillis() - start;

        // Then
        assertThat(duration).isLessThan(2000); // < 2 seconds
    }

    @Test
    void shouldHandleMaxTasksWithoutDegradation() {
        // Benchmark with increasing task counts
        for (int count : List.of(10, 50, 100)) {
            long duration = measureScheduleGeneration(count);
            assertThat(duration).isLessThan(2000);
        }
    }
}
```

### Test Coverage Goals

| Area | Target Coverage |
|------|-----------------|
| Scheduler Algorithm | 95% |
| Dependency Validation | 100% |
| Time Block Validation | 100% |
| Service Layer | 90% |
| Controller Layer | 85% |
| Mapper Layer | 80% |
| Frontend Components | 80% |
| **Overall** | **85%** |

### CI/CD Pipeline

```yaml
stages:
  - lint
  - test
  - build
  - deploy

lint:
  - frontend: eslint, prettier
  - backend: checkstyle, spotbugs

test:
  - unit: mvn test, npm run test:unit
  - integration: mvn verify -Pintegration
  - e2e: npm run test:e2e
  - coverage: enforce minimum 85%

build:
  - backend: mvn package
  - frontend: npm run build

deploy:
  - docker build
  - deploy to staging
  - smoke tests
  - deploy to production
```

---

## Technical Implementation Notes

### Backend Implementation (MyBatis-Plus)

1. **ORM Framework**: Must use MyBatis-Plus as the data access framework. Spring Data JPA and native MyBatis are prohibited.
2. **BaseMapper**: All Mapper interfaces must extend `com.baomidou.mybatisplus.core.mapper.BaseMapper<T>`.
3. **Service Implementation**: All Service implementation classes must extend `com.baomidou.mybatisplus.extension.service.impl.ServiceImpl<M, T>`.
4. **Entity Annotations**: Use MyBatis-Plus annotations for entity mapping:
   - `@TableName` for table mapping
   - `@TableId` for primary key configuration
   - `@TableField` for field mapping
5. **Pagination**: Use MyBatis-Plus pagination plugin `PaginationInnerInterceptor` for all paginated queries.
6. **Auto Fill**: Implement `MetaObjectHandler` for automatic population of `created_at` and `updated_at` fields.
7. **Query Wrapper**: Prefer `LambdaQueryWrapper` for type-safe query construction.
8. **XML Mappers**: Custom SQL queries should be placed in XML mapper files under `resources/mapper/`.

### Project Directory Constraints

- The backend code must reside in the `server/` directory.
- The frontend code must reside in the `client/` directory.
- These names are mandatory and must not be changed.

### Build and Run Commands

```bash
# Start backend
cd server
mvn spring-boot:run

# Start frontend
cd client
npm install
npm run dev
```