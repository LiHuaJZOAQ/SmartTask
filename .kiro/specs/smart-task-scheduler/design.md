# Design Document

## Overview

SmartTask is a full-stack web application (Spring Boot + MyBatis-Plus + MySQL backend, Vue 3 frontend) that organizes daily tasks based on dependency relationships and available time slots. The system uses topological-sorted scheduling to arrange sub-tasks in an optimal sequence, visualized through weekly and monthly calendar views. Directory names `server` and `client` are mandatory.

### Key Features & Constraints

| Feature / Constraint | Description / Limit |
|----------------------|-------------------|
| Task & Sub-task Management | Create/manage tasks with sub-tasks, dependencies, priorities, statuses |
| Time Block Management | Recurring weekly & one-time available time slots |
| Automatic Scheduling | Topological sort + greedy slot assignment, respects dependencies & priorities |
| Week View | 7-day calendar, 30-min increments, ±52 weeks navigation |
| Month View | Grid with task count badges (≤99 / "99+"), up to 3 titles/cell, day detail drawer |
| Rescheduling | Auto-reschedule on early completion or time block change |
| Auth & Data Isolation | JWT (HttpOnly cookie, ≤15min) + refresh token (≤7d, single-use), strict ownership |
| Response times | CRUD < 500ms single / < 2s batch; schedule gen < 2s |
| Task field limits | Title 200ch, desc 2000ch, duration 1-1140min, priority 1-5 |
| Sub-task duration | Sum ≤ parent duration (+10% tolerance) |
| Time block duration | 15-1440min |
| Password | BCrypt wf ≥ 10, strength rules enforced |
| Notification | ≥ 5s visibility after reschedule |

### Project Structure

```
SmartTask/
├── server/
│   ├── src/main/java/com/smarttask/
│   │   ├── controller/   # REST controllers
│   │   ├── service/      # Business logic
│   │   ├── mapper/       # MyBatis-Plus mappers
│   │   ├── entity/       # DB entities
│   │   ├── dto/          # Request/response DTOs
│   │   ├── scheduler/    # Topo sort + slot assignment
│   │   ├── security/     # JWT filter, BCrypt
│   │   ├── exception/    # @ControllerAdvice handler
│   │   └── SmarttaskApplication.java
│   ├── src/main/resources/mapper/  # MyBatis XML
│   └── pom.xml
├── client/
│   ├── src/
│   │   ├── views/        # Week, Month, Tasks, TimeBlocks, Auth
│   │   ├── components/   # Reusable UI components
│   │   ├── services/     # Axios API clients
│   │   ├── stores/       # Pinia
│   │   ├── router/       # Vue Router + auth guard
│   │   ├── styles/       # Design tokens (colors, typography, spacing)
│   │   └── utils/        # Date helpers, validators
│   ├── package.json
│   └── vite.config.js
└── README.md
```

### Design System (UI)

Cream canvas (#faf9f5) body, coral (#cc785c) primary, dark navy (#181715) product surfaces.

**Colors**: `{colors.primary}#cc785c` `{colors.canvas}#faf9f5` `{colors.surface-card}#efe9de` `{colors.surface-dark}#181715` `{colors.ink}#141413` `{colors.body}#3d3d3a` `{colors.muted}#6c6a64` `{colors.success}#5db872` `{colors.warning}#d4a017` `{colors.error}#c64545` `{colors.info}#5b8bd4`

**Typography**: Copernicus display (400, negative tracking) + StyreneB sans body. Hierarchy: display-xl 64px → display-sm 28px → title-lg 22px → body-md 16px → caption 13px → code 14px (JetBrains Mono).

**Spacing**: 4px base. Tokens: xxs 4 · xs 8 · sm 12 · md 16 · lg 24 · xl 32 · xxl 48 · section 96.

**Shapes**: `{rounded.sm}6px` `{rounded.md}8px` `{rounded.lg}12px` `{rounded.xl}16px` `{rounded.pill}9999px`.

**Component catalog** (key UI elements):
- `top-nav` — 64px cream bar, SmartTask mark + wordmark left, menu center, avatar+logout right
- `button-primary` — coral bg (#cc785c), white text, 40px h, 8px radius
- `button-secondary` — cream bg + hairline border
- `task-card` — #efe9de bg, 12px radius, carries status chip + priority + duration
- `subtask-row` — nested under task-card, #faf9f5 bg, checkbox + title + status chip
- `timeblock-card` — cream + hairline, shows day/date, start-end, type chip
- `week-view-container` — #181715 bg, 16px radius, 7 day-columns with coral sub-task blocks
- `month-view-container` — cream bg, 7-col grid, day cells with count badges
- `day-detail-drawer` — right-side panel, listing sub-tasks on clicked day
- `dependency-dialog` — modal for delete-with-dependents resolution
- `notification-toast` — top-right, dark bg, ≥5s for reschedule events
- `status-chip` — pill, transparent + border in status color, uppercase label
- `text-input` — cream bg, 8px radius, 40px h, coral focus ring
- `current-day-highlight` — entire day column in #252320, 1px coral right edge
- `current-time-indicator` — 1px coral horizontal line, re-evaluated every 60s
- `time-ruler` — 90px left column, 00:00–23:30 in caption, JetBrains Mono

**Responsive**: Mobile <768px (hamburger, stacked cards, day-by-day Week), Tablet 768-1024, Desktop 1024-1440, Wide >1440 (max 1200px content).

---

## Architecture

```
┌─────────────────────────────────────────────────────────────────────────┐
│                           Client (Browser)                              │
│  ┌───────────────────────────────────────────────────────────────────┐  │
│  │                       Vue 3 Frontend (client/)                    │  │
│  │  ┌──────────┐ ┌──────────┐ ┌──────────┐ ┌────────┐ ┌──────────┐  │  │
│  │  │Week View │ │Month View│ │Task Mgmt │ │Auth    │ │Notif.    │  │  │
│  │  │Component │ │Component │ │Component │ │Views   │ │Toast(≥5s)│  │  │
│  │  └──────────┘ └──────────┘ └──────────┘ └────────┘ └──────────┘  │  │
│  │  ┌──────────────────────────────────────────────────────────────┐ │  │
│  │  │ Axios (withCredentials) + Pinia Stores + Vue Router          │ │  │
│  │  └───────────────────────────┬──────────────────────────────────┘ │  │
│  └──────────────────────────────┼─────────────────────────────────────┘
└─────────────────────────────────┼───────────────────────────────────────┘
                                  │ HTTPS / JSON (HttpOnly cookies: ACCESS_TOKEN + REFRESH_TOKEN + XSRF-TOKEN)
┌─────────────────────────────────▼───────────────────────────────────────┐
│  ┌───────────────────────────────────────────────────────────────────┐  │
│  │              Spring Boot Backend (server/)                        │  │
│  │  ┌─────────────────────────────────────────────────────────────┐  │  │
│  │  │  Security: JWT Filter, BCrypt, CORS, CSRF                   │  │  │
│  │  ├─────────────────────────────────────────────────────────────┤  │  │
│  │  │  Controllers: Auth, Task, SubTask, TimeBlock, Schedule      │  │  │
│  │  ├─────────────────────────────────────────────────────────────┤  │  │
│  │  │  Services: Auth, Task, SubTask, TimeBlock, Scheduler        │  │  │
│  │  ├─────────────────────────────────────────────────────────────┤  │  │
│  │  │  Scheduler Engine: Kahn topo sort + greedy slot assignment  │  │  │
│  │  ├─────────────────────────────────────────────────────────────┤  │  │
│  │  │  Mappers (MyBatis-Plus): User, Task, SubTask, TimeBlock,... │  │  │
│  │  ├─────────────────────────────────────────────────────────────┤  │  │
│  │  │  @ControllerAdvice Global Exception Handler                 │  │  │
│  │  └─────────────────────────────────────────────────────────────┘  │  │
│  └──────────────────────────────┼─────────────────────────────────────┘
└─────────────────────────────────┼───────────────────────────────────────┘
                                  │ JDBC via MyBatis-Plus
┌─────────────────────────────────▼───────────────────────────────────────┐
│  users ──1:N── tasks ──1:N── sub_tasks ──M:N── sub_task_dependencies   │
│  users ──1:N── time_blocks                                              │
│  sub_tasks ──1:N── scheduled_sub_tasks                                  │
└─────────────────────────────────────────────────────────────────────────┘
```

### Layer Responsibilities

| Layer | Role |
|-------|------|
| `client` (Vue 3) | Render views, Axios with `withCredentials:true`, JWT in HttpOnly cookie (JS never reads), Pinia stores |
| Security | `OncePerRequestFilter` reads `ACCESS_TOKEN` cookie, validates JWT, populates `SecurityContext`. Refresh filter on expiry |
| Controller | `@Valid` request validation, DTO mapping, `@PreAuthorize` ownership checks |
| Service | `@Transactional` business logic, dependency validation, status propagation |
| Scheduler Engine | Kahn topo sort → priority sort → greedy slot assignment with split support |
| Mapper (MyBatis-Plus) | `BaseMapper<T>`, `LambdaQueryWrapper`, XML for custom queries |
| Database | MySQL 8.0+, normalized (3NF), FK constraints, indexes on user_id/status/scheduled_date |

### Design Patterns: Controller-Service-Mapper, DTO, Kahn's Algorithm, Greedy Assignment, Transaction Script, Strategy (pluggable scheduling), Observer (rescheduling triggers), JWT Filter Chain.

### Data Flow: Scheduling

1. Create task + sub-tasks + dependencies → `POST /api/tasks` (transactions: parent + sub-tasks + dependencies)
2. Create time blocks → `POST /api/timeblocks/recurring|onetime`
3. "Generate Schedule" → `POST /api/schedule/generate`
4. Server: load pending sub-tasks + time blocks → Kahn sort → priority sort → expand time blocks → greedy assign/split → persist
5. Client refreshes Week/Month views

---

## Components and Interfaces

### UI Design Tokens

Tokens defined as CSS custom properties in `client/src/styles/tokens.css`; never inline hex values.

- **Colors**: `--color-primary: #cc785c` `--color-canvas: #faf9f5` `--color-surface-card: #efe9de` `--color-surface-dark: #181715` `--color-ink: #141413` `--color-body: #3d3d3a` `--color-muted: #6c6a64` `--color-success: #5db872` `--color-warning: #d4a017` `--color-error: #c64545` `--color-info: #5b8bd4` `--color-on-primary: #ffffff` `--color-on-dark: #faf9f5` `--color-hairline: #e6dfd8`
- **Typography**: `--font-display: Copernicus, Tiempos Headline, serif` `--font-body: StyreneB, Inter, sans-serif` `--font-code: JetBrains Mono, monospace`
- **Spacing**: `--spacing-section: 96px` `--spacing-xxl: 48px` `--spacing-xl: 32px` `--spacing-lg: 24px` `--spacing-md: 16px` `--spacing-sm: 12px` `--spacing-xs: 8px`
- **Rounded**: `--rounded-xl: 16px` `--rounded-lg: 12px` `--rounded-md: 8px` `--rounded-sm: 6px` `--rounded-pill: 9999px`

Status mapping: pending=muted hollow, in-progress=info pulse, completed=success strikethrough, blocked=error lock, ready=success check.

### Frontend Components

#### AuthView
```typescript
interface AuthView {
  login(creds: LoginRequest): Promise<AuthResponse>;
  register(payload: RegisterRequest): Promise<AuthResponse>;
  storeToken(token: string, expiresIn: number): void;
  clearToken(): void;
}
interface LoginRequest { usernameOrEmail: string; password: string; }
interface RegisterRequest { username: string; email: string; password: string; } // min 8ch, strength enforced server-side
interface AuthResponse { token: string; expiresIn: number; user: UserDTO; }
```

#### TaskView
```typescript
interface TaskView {
  createTask(req: CreateTaskRequest): Promise<TaskDTO>;
  updateTask(taskId: number, req: UpdateTaskRequest): Promise<TaskDTO>;
  deleteTask(taskId: number, options: DeleteOptions): Promise<void>;
  getTasks(filter?: TaskFilter): Promise<TaskDTO[]>;
  getTaskDetail(taskId: number): Promise<TaskDetailDTO>;
  markSubTaskCompleted(subTaskId: number, completionTime?: string): Promise<SubTaskDTO>;
  markSubTaskIncomplete(subTaskId: number): Promise<SubTaskDTO>;
}
interface CreateTaskRequest {
  title: string; description: string; estimatedDuration: number;
  priority: number; subTasks: SubTaskInput[]; dependencies?: DependencyInput[];
}
interface SubTaskInput { title: string; estimatedDuration: number; tempId: string; }
interface DependencyInput { subTaskTempId: string; prereqSubTaskTempId: string; }
interface DeleteOptions { strategy: 'remove-prereq' | 'reassign' | 'cancel'; reassignments?: { subTaskId: number; newPrereqIds: number[] }[]; }
interface TaskDTO { id: number; title: string; description: string; estimatedDuration: number; priority: number; status: 'pending'|'in-progress'|'completed'; subTasks: SubTaskDTO[]; createdAt: string; updatedAt: string; completedAt: string|null; }
interface SubTaskDTO { id: number; parentTaskId: number; title: string; estimatedDuration: number; priority: number; status: 'pending'|'in-progress'|'completed'; prerequisiteSubTaskIds: number[]; dependentSubTaskIds: number[]; scheduledAt: ScheduledSubTaskDTO|null; completedAt: string|null; }
```

#### TimeBlockView
```typescript
interface TimeBlockView {
  createRecurring(req: RecurringTimeBlockRequest): Promise<TimeBlockDTO>;
  createOneTime(req: OneTimeTimeBlockRequest): Promise<TimeBlockDTO>;
  updateTimeBlock(id: number, req: UpdateTimeBlockRequest): Promise<TimeBlockDTO>;
  deleteTimeBlock(id: number): Promise<void>;
  getAll(): Promise<TimeBlockDTO[]>;
  getWeeklyOverview(weekStart: string): Promise<TimeBlockDTO[]>;
}
interface RecurringTimeBlockRequest { dayOfWeek: number; startTime: string; endTime: string; }
interface OneTimeTimeBlockRequest { date: string; startTime: string; endTime: string; }
interface TimeBlockDTO { id: number; type: 'recurring'|'one-time'; dayOfWeek?: number; date?: string; startTime: string; endTime: string; duration: number; }
```

#### WeekView
```typescript
const WEEK_NAV_MIN = -52, WEEK_NAV_MAX = 52;
interface WeekView {
  render(weekStart: Date): Promise<void>;
  navigateToWeek(offset: number): Promise<void>; // throws WeekNavigationOutOfBoundsError at ±52
  getScheduledSubTasks(weekStart: string, weekEnd: string): Promise<ScheduledSubTaskDTO[]>;
  highlightCurrentDay(): void;
  showCurrentTimeIndicator(): void;
}
class WeekNavigationOutOfBoundsError extends Error { readonly code = 'WEEK_NAV_OUT_OF_BOUNDS'; }
```
Displays: 7-day calendar (Mon start), 30-min slots 00:00–23:30, sub-task blocks (title/duration/dependency status), current day highlight, current time line, shaded time blocks, 90px time-ruler.

#### MonthView
```typescript
export const WEEK_DAY_ORDER = [1,2,3,4,5,6,7]; // Mon..Sun
interface MonthView {
  render(month: number, year: number): Promise<void>;
  navigateToMonth(offset: number): Promise<void>;
  getTaskCounts(month: number, year: number): Promise<Map<string, number>>;
  showDayDetails(date: string): Promise<SubTaskDetailDTO[]>;
}
interface SubTaskDetailDTO { id: number; taskTitle: string; subTaskTitle: string; scheduledTime: string; duration: number; status: string; }
```
Grid: 7 cols Mon-Sun, 5-6 rows, padding days from prev/next month. Badges ≤99/"99+", max 3 titles/cell by priority. Click → day-detail-drawer.

#### NotificationToast
```typescript
const RESCHEDULE_NOTIFICATION_MIN_DURATION_MS = 5000;
interface NotificationToast { show(props: {message:string; type:string; durationMs:number}): string; dismiss(id:string): void; }
```
For `type:'reschedule'`, `durationMs < 5000` throws `RescheduleDurationViolation`.

#### DependencyDialog
```typescript
interface DependencyDialog { open(affected: SubTaskSummary[], deletedTitle: string): Promise<DeleteResolution>; }
interface DeleteResolution { strategy: 'remove-prereq'|'reassign'|'cancel'; reassignments?: {subTaskId:number; newPrereqIds:number[]}[]; }
interface SubTaskSummary { id: number; title: string; currentPrereqIds: number[]; parentTaskTitle: string; availablePrereqCandidates: {id:number; title:string}[]; }
```
Two-stage dialog: (1) choice between "Reassign prerequisites" (recommended) and "Remove as prerequisite" (with warning), (2) inline per-sub-task multi-select for new prerequisites. Server pre-filters candidates to avoid cycles.

### Backend Services

```java
public interface AuthService {
    AuthResponse register(RegisterRequest request);
    AuthResponse login(LoginRequest request);
    AuthResponse refresh(String refreshToken);
    void logout(Long userId);
    UserDTO getCurrentUser(Long userId);
}
// Password strength: 8-100ch, ≥1 upper, ≥1 lower, ≥1 digit, ≥1 special, != username, != email
public interface UserService { UserDTO getById(Long id); UserDTO getByUsername(String u); UserDTO getByEmail(String e); boolean existsByUsernameOrEmail(String u, String e); }
public interface TaskService {
    TaskDTO createTask(CreateTaskRequest req, Long userId);
    TaskDTO updateTask(Long id, UpdateTaskRequest req, Long userId);
    void deleteTask(Long id, DeleteOptions options, Long userId); // @Transactional: ownership→dependents→strategy→cascade delete
    List<TaskDTO> getAllTasks(Long userId);
    TaskDTO getTaskById(Long id, Long userId);
    TaskDTO addSubTask(Long taskId, SubTaskInput input, Long userId);
    void deleteSubTask(Long subTaskId, DeleteOptions opt, Long userId);
}
public interface SubTaskService {
    SubTaskDTO getById(Long id, Long userId);
    SubTaskDTO markCompleted(Long id, LocalDateTime completionTime, Long userId);
    SubTaskDTO markIncomplete(Long id, Long userId);
    void addDependency(Long subTaskId, Long prereqId, Long userId);
    void removeDependency(Long subTaskId, Long prereqId, Long userId);
    void validateNoCircularDependency(Long subTaskId, Long prereqId);
    void deleteSubTask(Long subTaskId, DeleteOptions opt, Long userId);
}
public interface TimeBlockService {
    TimeBlockDTO createRecurring(RecurringTimeBlockRequest req, Long userId);
    TimeBlockDTO createOneTime(OneTimeTimeBlockRequest req, Long userId);
    TimeBlockDTO updateTimeBlock(Long id, UpdateTimeBlockRequest req, Long userId);
    void deleteTimeBlock(Long id, Long userId);  // reschedules affected sub-tasks
    List<TimeBlockDTO> getAll(Long userId);
    List<TimeBlockDTO> getWeeklyOverview(LocalDate weekStart, Long userId);
    void validateNoOverlap(TimeBlockRequest req, Long userId); // checks recurring vs recurring & one-time vs recurring within 12mo window
}
public interface SchedulerService {
    ScheduleResultDTO generateSchedule(Long userId);
    ScheduleResultDTO rescheduleAfterCompletion(Long subTaskId, LocalDateTime completionTime, Long userId);
    ScheduleResultDTO rescheduleAfterTimeBlockChange(Long userId);
    List<ScheduledSubTaskDTO> getScheduledInRange(LocalDate start, LocalDate end, Long userId);
    List<String> getUnschedulableSubTaskNames(Long userId);
    List<TimeSlot> expandTimeBlocks(List<TimeBlockDTO> blocks, LocalDate from, LocalDate to);
}
public record ScheduleResultDTO(List<ScheduledSubTaskDTO> scheduled, List<String> unschedulableNames, boolean rescheduled, String notificationMessage) {}
```

### Scheduler Algorithm

```
Input: pending sub-tasks, time blocks, scheduleFrom, scheduleTo
  1. Build dependency graph (adjacency list)
  2. Kahn topological sort → linear order
  3. Initialize ready queue (in-degree 0), sorted by priority ASC then id
  4. Expand time blocks into continuous intervals across [from, to]
  5. For each slot (chronological):
     - Poll ready queue to find first sub-task that fits (re-insert non-fitting ones)
     - Assign leading portion via assignOrAppend()
     - If fully scheduled: remove from queue, add dependents whose all prereqs are completed
  6. Remaining unassigned sub-tasks → unschedulable list
  7. Persist all ScheduledSubTask rows in @Transactional
Output: scheduled assignments (split across multiple rows per sub-task if needed) + unschedulable names
```

```java
// Core scheduler pseudocode
public ScheduleResultDTO generateSchedule(Long userId) {
    List<SubTask> pending = subTaskMapper.findPendingByUserId(userId);
    List<TimeBlock> blocks = timeBlockMapper.findByUserId(userId);
    List<TimeSlot> slots = expandTimeBlocks(blocks, LocalDate.now(), LocalDate.now().plusDays(84));
    Map<Long, List<Long>> graph = buildGraph(pending);
    Deque<Long> ordered = kahnTopologicalSort(graph);
    Map<Long, List<ScheduledSubTask>> assignments = new LinkedHashMap<>();
    List<String> unschedulable = new ArrayList<>();
    Queue<Long> ready = new PriorityQueue<>(Comparator.comparingInt((Long id) -> pendingMap.get(id).getPriority()).thenComparingLong(Long::valueOf));
    ready.addAll(ordered.stream().filter(id -> graph.get(id).isEmpty()).toList());

    for (TimeSlot slot : slots) {
        if (ready.isEmpty()) break;
        List<Long> skipped = new ArrayList<>();
        Long subTaskId = null;
        while (!ready.isEmpty()) {
            Long cid = ready.poll();
            if (canFit(pendingMap.get(cid), slot)) { subTaskId = cid; break; }
            skipped.add(cid);
        }
        ready.addAll(skipped);
        if (subTaskId == null) continue;
        SubTask st = pendingMap.get(subTaskId);
        assignOrAppend(assignments, st, slot);  // partially fill if slot < remaining
        if (fullyScheduled(st, assignments)) {
            for (Long dep : dependentsOf(subTaskId))
                if (allPrereqsCompleted(dep, subTaskMapper)) ready.add(dep);
        }
    }
    for (Long id : ordered) if (!assignments.containsKey(id)) unschedulable.add(pendingMap.get(id).getTitle());
    List<ScheduledSubTaskDTO> flat = assignments.values().stream().flatMap(List::stream).toList();
    return new ScheduleResultDTO(flat, unschedulable, false, null);
}
```

### REST API Endpoints

| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| POST | `/api/auth/register` | Public | Register; sets ACCESS_TOKEN + REFRESH_TOKEN cookies |
| POST | `/api/auth/login` | Public | Login; sets cookies |
| POST | `/api/auth/refresh` | Cookie | Rotate tokens; sets new cookies |
| POST | `/api/auth/logout` | Required | Revoke refresh token; clear cookies |
| GET | `/api/auth/me` | Required | Current user |
| GET | `/api/users/{id}` | Required+owner | User by ID (self only) |
| POST | `/api/tasks` | Required | Create task w/ sub-tasks + dependencies |
| GET | `/api/tasks` | Required | List all tasks |
| GET | `/api/tasks/{id}` | Required+owner | Task detail |
| PUT | `/api/tasks/{id}` | Required+owner | Update task |
| DELETE | `/api/tasks/{id}` | Required+owner | Delete task (with dependency resolution) |
| POST | `/api/tasks/{id}/subtasks` | Required+owner | Add sub-task |
| PUT | `/api/tasks/{tid}/subtasks/{sid}` | Required+owner | Update sub-task |
| DELETE | `/api/tasks/{tid}/subtasks/{sid}` | Required+owner | Delete sub-task |
| POST | `/api/tasks/{tid}/subtasks/{sid}/complete` | Required+owner | Mark complete (optional completion time) |
| POST | `/api/tasks/{tid}/subtasks/{sid}/incomplete` | Required+owner | Revert to incomplete |
| POST | `/api/subtasks/{sid}/dependencies/{prereqId}` | Required+owner | Add dependency |
| DELETE | `/api/subtasks/{sid}/dependencies/{prereqId}` | Required+owner | Remove dependency |
| POST | `/api/timeblocks/recurring` | Required | Create recurring block |
| POST | `/api/timeblocks/onetime` | Required | Create one-time block |
| GET | `/api/timeblocks` | Required | All time blocks |
| GET | `/api/timeblocks/weekly?weekStart={d}` | Required | Weekly overview |
| PUT | `/api/timeblocks/{id}` | Required+owner | Update time block |
| DELETE | `/api/timeblocks/{id}` | Required+owner | Delete (reschedules affected) |
| POST | `/api/schedule/generate` | Required | Generate schedule |
| GET | `/api/schedule?start={d}&end={d}` | Required | Scheduled sub-tasks in range |
| GET | `/api/schedule/unschedulable` | Required | Unschedulable sub-tasks list |

---

## Data Models

### Entity-Relationship Diagram

```
users (id PK, username UQ, email UQ, password_hash, created_at, updated_at)
  │ 1:N
  ├── tasks (id PK, user_id FK, title, description, estimated_duration, priority, status, created_at, updated_at, completed_at)
  │     │ 1:N
  │     └── sub_tasks (id PK, parent_task_id FK, user_id FK, title, estimated_duration, priority, status, created_at, updated_at, completed_at)
  │           │ 1:N ── sub_task_dependencies (id PK, sub_task_id FK, prereq_sub_task_id FK, created_at)
  │           │ 1:N ── scheduled_sub_tasks (id PK, sub_task_id FK, user_id FK, scheduled_date, start_time, end_time, duration, ...)
  └── time_blocks (id PK, user_id FK, type, day_of_week, date, start_time, end_time, created_at)
```

### Database Schema

```sql
CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(100) NOT NULL UNIQUE,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_username (username), INDEX idx_email (email)
);

CREATE TABLE refresh_tokens (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL, token_hash VARCHAR(255) NOT NULL UNIQUE,
    issued_at TIMESTAMP NOT NULL, expires_at TIMESTAMP NOT NULL,
    revoked_at TIMESTAMP NULL, replaced_by_token_hash VARCHAR(255) NULL,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_user_id (user_id), INDEX idx_token_hash (token_hash), INDEX idx_expires_at (expires_at)
);

CREATE TABLE tasks (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL, title VARCHAR(200) NOT NULL, description VARCHAR(2000),
    estimated_duration INT NOT NULL CHECK (estimated_duration BETWEEN 1 AND 1140),
    priority INT NOT NULL CHECK (priority BETWEEN 1 AND 5),
    status VARCHAR(20) NOT NULL DEFAULT 'pending' CHECK (status IN ('pending','in-progress','completed')),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    completed_at TIMESTAMP NULL,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_user_id (user_id), INDEX idx_task_status (status), INDEX idx_priority (priority)
);

CREATE TABLE sub_tasks (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    parent_task_id BIGINT NOT NULL, user_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    estimated_duration INT NOT NULL CHECK (estimated_duration BETWEEN 1 AND 1140),
    priority INT NOT NULL CHECK (priority BETWEEN 1 AND 5),
    status VARCHAR(20) NOT NULL DEFAULT 'pending' CHECK (status IN ('pending','in-progress','completed')),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    completed_at TIMESTAMP NULL,
    FOREIGN KEY (parent_task_id) REFERENCES tasks(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_parent_task_id (parent_task_id), INDEX idx_sub_task_user_id (user_id), INDEX idx_sub_task_status (status)
);

CREATE TABLE sub_task_dependencies (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sub_task_id BIGINT NOT NULL, prereq_sub_task_id BIGINT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (sub_task_id) REFERENCES sub_tasks(id) ON DELETE CASCADE,
    FOREIGN KEY (prereq_sub_task_id) REFERENCES sub_tasks(id) ON DELETE CASCADE,
    UNIQUE KEY uk_sub_task_prereq (sub_task_id, prereq_sub_task_id),
    CHECK (sub_task_id != prereq_sub_task_id),
    INDEX idx_sub_task_id (sub_task_id), INDEX idx_prereq_sub_task_id (prereq_sub_task_id)
);

CREATE TABLE time_blocks (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    type VARCHAR(20) NOT NULL CHECK (type IN ('recurring','one-time')),
    day_of_week TINYINT NULL CHECK (day_of_week BETWEEN 1 AND 7),
    date DATE NULL, start_time TIME NOT NULL, end_time TIME NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_user_id (user_id), INDEX idx_day_of_week (day_of_week), INDEX idx_date (date),
    CONSTRAINT chk_type CHECK ((type='recurring' AND day_of_week IS NOT NULL AND date IS NULL) OR (type='one-time' AND day_of_week IS NULL AND date IS NOT NULL)),
    CONSTRAINT chk_duration CHECK (end_time > start_time)  -- app-layer validates 15-1440min
);

CREATE TABLE scheduled_sub_tasks (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sub_task_id BIGINT NOT NULL, user_id BIGINT NOT NULL,
    scheduled_date DATE NOT NULL, start_time TIME NOT NULL, end_time TIME NOT NULL,
    duration INT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (sub_task_id) REFERENCES sub_tasks(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_sub_task_id (sub_task_id), INDEX idx_scheduled_date (scheduled_date),
    INDEX idx_user_scheduled_date (user_id, scheduled_date)
);
-- Note: NO UNIQUE on sub_task_id (split sub-tasks have multiple rows).
-- Cross-day: end_time < start_time means next calendar day.
-- user_id denormalized for direct calendar queries.
```

### DTO Definitions

```java
public record RegisterRequest(@NotBlank @Size(max=100) String username, @NotBlank @Email @Size(max=255) String email, @NotBlank @Size(min=8,max=100) String password) {}
public record LoginRequest(@NotBlank String usernameOrEmail, @NotBlank String password) {}
public record AuthResponse(UserDTO user) {}  // tokens in HttpOnly cookies only
public record UserDTO(Long id, String username, String email, LocalDateTime createdAt) {}

public record CreateTaskRequest(@NotBlank @Size(max=200) String title, @Size(max=2000) String description, @Min(1) @Max(1140) Integer estimatedDuration, @Min(1) @Max(5) Integer priority, @NotNull @Size(min=1) List<SubTaskInput> subTasks, List<SubTaskDependencyInput> dependencies) {}
public record SubTaskInput(@NotBlank @Size(max=200) String title, @Min(1) @Max(1140) Integer estimatedDuration, @Min(1) @Max(5) Integer priority, @NotBlank @Size(max=36) String tempId) {}  // tempId = client-generated UUID v4, resolved server-side
public record SubTaskDependencyInput(@NotBlank @Size(max=36) String subTaskTempId, @NotBlank @Size(max=36) String prereqSubTaskTempId) {}
public record UpdateTaskRequest(@Size(max=200) String title, @Size(max=2000) String description, @Min(1) @Max(1140) Integer estimatedDuration, @Min(1) @Max(5) Integer priority) {}
public record TaskDTO(Long id, String title, String description, Integer estimatedDuration, Integer priority, TaskStatus status, List<SubTaskDTO> subTasks, LocalDateTime createdAt, LocalDateTime updatedAt, LocalDateTime completedAt) {}
public record SubTaskDTO(Long id, Long parentTaskId, String title, Integer estimatedDuration, Integer priority, TaskStatus status, List<Long> prereqSubTaskIds, List<Long> dependentSubTaskIds, LocalDateTime createdAt, LocalDateTime updatedAt, LocalDateTime completedAt) {}

public record RecurringTimeBlockRequest(@NotNull @Min(1) @Max(7) Integer dayOfWeek, @NotNull LocalTime startTime, @NotNull LocalTime endTime) {}
public record OneTimeTimeBlockRequest(@NotNull LocalDate date, @NotNull LocalTime startTime, @NotNull LocalTime endTime) {}
public record UpdateTimeBlockRequest(LocalTime startTime, LocalTime endTime, Integer dayOfWeek, LocalDate date) {}
public record TimeBlockDTO(Long id, TimeBlockType type, Integer dayOfWeek, LocalDate date, LocalTime startTime, LocalTime endTime, Integer duration, LocalDateTime createdAt) {}

public record ScheduledSubTaskDTO(Long id, Long subTaskId, Long parentTaskId, String subTaskTitle, String parentTaskTitle, LocalDate scheduledDate, LocalTime startTime, LocalTime endTime, Integer duration, TaskStatus status, String dependencyStatus) {}
public record ScheduleResultDTO(List<ScheduledSubTaskDTO> scheduledSubTasks, List<String> unschedulableSubTaskNames, Boolean rescheduled, String notificationMessage) {}

public record DeleteOptions(@NotNull DeleteStrategy strategy, List<ReassignmentInput> reassignments) {}
public record ReassignmentInput(@NotNull Long subTaskId, @NotNull List<Long> newPrereqSubTaskIds) {}
public enum DeleteStrategy { REMOVE_PREREQ, EASSIGN, CANCEL }
public enum TaskStatus { PENDING, IN_PROGRESS, COMPLETED }
public enum TimeBlockType { RECURRING, ONE_TIME }
public enum DependencyStatus { BLOCKED, EADY }
```

**Delete-Strategy Resolution** runs inside `@Transactional`: `CANCEL` → throw `DeletionCancelledException` (409); `REMOVE_PREREQ` → delete dependency rows, recompute statuses; `REASSIGN` → validate inputs + no cycles, replace prereq sets, recompute statuses. Only `CANCEL` leaves the graph untouched.

---

## Correctness Properties

### Property 1: No Circular Dependencies
Dependency graph must be a DAG. DFS cycle detection on every add; `CIRCULAR_DEPENDENCY` error on violation. **Validates: Requirements 1.5**

### Property 2: Topological Order Scheduling
Kahn's algorithm ensures sub-tasks scheduled only after all prereqs are scheduled. **Validates: Requirements 3.2**

### Property 3: Prerequisite Completion Before Start
Sub-task start ≥ max end time of all prereqs; cannot be in-progress/completed unless all prereqs completed. **Validates: Requirements 1.11, 6.1**

### Property 4: Status Propagation on Completion
When sub-task completed, all dependents with all prereqs completed → in-progress (same transaction). **Validates: Requirements 1.11**

### Property 5: Parent Task Status Aggregation
Parent completed only when ALL sub-tasks completed. **Validates: Requirements 1.10**

### Property 6: Duration Fit Constraint

Total assigned duration ≥ estimated duration; split across discrete slots allowed. 
**Validates: Requirements 3.3,3.4**

### Property 7: Sub-task Duration Sum
Sum of sub-task durations ≤ parent duration × 1.1 (10% tolerance). **Validates: Requirements 1.2**

### Property 8: Priority Respect
Higher priority (lower number) scheduled first; ready queue sorted by priority ASC. **Validates: Requirements 3.5**

### Property 9: Earliest Available Slot
Greedy chronological assignment. **Validates: Requirements 3.3**

### Property 10: Time Block Non-Overlap
`new_start < existing_end AND new_end > existing_start` → reject with `TIME_BLOCK_OVERLAP` (409). Adjacent blocks allowed. **Validates: Requirements 2.5**

### Property 11: Valid Time Block Duration
15-1440 min, start < end. **Validates: Requirements 2.1-2.2, 2.6**

### Property 12: Rescheduling on Early Completion
If completed before scheduled end, attempt earlier slots for dependents; else maintain + notify ≥5s. **Validates: Requirements 6.4-6.5, 6.7**

### Property 13: Status Reversion Propagation
Reverting sub-task to pending → revert all dependents with no other pending prereqs → pending. **Validates: Requirements 6.6**

### Property 14: Completion Time Recording
Record completion_time (supplied or server time); immutable; cannot be future. **Validates: Requirements 6.2-6.3**

### Property 15: Authentication Required
All endpoints except register/login require valid ACCESS_TOKEN cookie; 401 if missing, 403 if wrong owner. **Validates: Requirements 8.2, 8.5-8.7**

### Property 16: Cross-Day Scheduling
Slot expansion spans day boundaries; scheduled_sub_tasks end_time < start_time = next day. **Validates: Requirements 3.8**

### Property 17: Recalculation on Time Block Change
Schedule recalculated on time block add/modify/delete; completed sub-tasks preserved. **Validates: Requirements 2.3, 3.7**

### Property 18: Delete with Dependency Resolution
Dialog offering REASSIGN (default) / REMOVE_PREREQ / CANCEL; CANCEL returns 409. **Validates: Requirements 1.6**

### Property 19: Data Save Latency
Single ops < 500ms, batch < 2s; transactions with rollback on failure. **Validates: Requirements 7.1-7.4**

### Property 20: Index Coverage
Indexes on user_id, scheduled_date, status created during init. **Validates: Requirements 7.5**

### Property 21: Password Hashing
BCrypt wf ≥ 10; never log or return plaintext. **Validates: Requirements 8.3**

### Property 22: Unschedulable Notification
Unschedulable sub-task names returned in ScheduleResultDTO.unschedulableSubTaskNames. **Validates: Requirements 3.6**

### Property 23: Week View Navigation Bounds
±52 weeks; buttons disabled at boundary; navigateToWeek throws WeekNavigationOutOfBoundsError. **Validates: Requirements 4.5**

### Property 24: Week View Time Granularity
30-min increments 00:00-23:30; blocks proportional to actual duration. **Validates: Requirements 4.2-4.3**

### Property 25: Month View Display
7-col grid, padding days, ≤3 titles/cell, count badge ≤99/"99+", visual highlight. **Validates: Requirements 5.1-5.4, 5.7**

### Property 26: Month View Day Detail
Click day → detail panel listing sub-tasks with time, duration, status. **Validates: Requirements 5.6**

---

## Error Handling

| Error Code | Condition | HTTP | Message |
|-----------|-----------|------|---------|
| `TASK_TITLE_TOO_LONG` | Title > 200ch | 400 | "Task title must not exceed 200 characters" |
| `TASK_DESCRIPTION_TOO_LONG` | Desc > 2000ch | 400 | "Task description must not exceed 2000 characters" |
| `TASK_DURATION_INVALID` | Duration ∉ [1,1140] | 400 | "Task duration must be between 1 and 1140 minutes" |
| `TASK_PRIORITY_INVALID` | Priority ∉ [1,5] | 400 | "Task priority must be between 1 and 5" |
| `SUBTASK_DURATION_SUM_MISMATCH` | Sub-task sum > parent×1.1 | 400 | "Sum of sub-task durations must not exceed parent task duration by more than 10%" |
| `CIRCULAR_DEPENDENCY` | Adding dep creates cycle | 400 | "Cannot add dependency: circular dependency detected" |
| `SELF_DEPENDENCY` | Sub-task depends on itself | 400 | "Sub-task cannot depend on itself" |
| `TIME_BLOCK_OVERLAP` | Overlaps existing | 409 | "Time block overlaps with an existing time block" |
| `TIME_BLOCK_DURATION_INVALID` | Duration ∉ [15,1440] | 400 | "Time block duration must be between 15 and 1440 minutes" |
| `TIME_BLOCK_START_AFTER_END` | Start ≥ End | 400 | "Start time must be before end time" |
| `WEEK_NAV_OUT_OF_BOUNDS` | Offset outside ±52 | 400 | "Week navigation is limited to ±52 weeks" |
| `TASK_NOT_FOUND` | Task ID missing | 404 | "Task not found" |
| `SUBTASK_NOT_FOUND` | Sub-task ID missing | 404 | "Sub-task not found" |
| `TIME_BLOCK_NOT_FOUND` | Time block ID missing | 404 | "Time block not found" |
| `USER_NOT_FOUND` | User ID missing | 404 | "User not found" |
| `USERNAME_TAKEN` | Duplicate username | 409 | "Username is already taken" |
| `EMAIL_TAKEN` | Duplicate email | 409 | "Email is already registered" |
| `INVALID_CREDENTIALS` | Wrong login | 401 | "Invalid username or password" |
| `UNAUTHORIZED` | Missing/invalid JWT | 401 | "Authentication required" |
| `FORBIDDEN` | Wrong resource owner | 403 | "Access denied: resource belongs to another user" |
| `VALIDATION_FAILED` | @Valid failure | 400 | Field-level error details |
| `DATABASE_ERROR` | Persistence failure | 500 | "Database operation failed; changes have been rolled back" |
| `DELETION_CANCELLED` | User picked CANCEL | 409 | "Deletion cancelled by user; entity and dependencies unchanged" |
| `WEAK_PASSWORD` | Fails strength rules | 400 | Names the violated rule |
| `RESCHEDULE_DURATION_TOO_SHORT` | Reschedule toast <5s | 400 | "Reschedule notifications require durationMs >= 5000" |
| `INTERNAL_ERROR` | Unhandled exception | 500 | "An unexpected error occurred" |

**Global handler**: `@RestControllerAdvice` with `@ExceptionHandler` per exception type. All responses return `ErrorResponse(errorCode, message, timestamp)`.

---

## Testing Strategy

**Pyramid**: 70% unit (80-100 tests) / 20% integration (15-20 tests) / 10% E2E (5-8 tests).

**Coverage targets**: Scheduler 95%, Dependency validation 100%, Time block validation 100%, Service 90%, Controller 85%, Mapper 80%, Security 95%, Frontend 80%. Overall 85%.

### Key Unit Tests

```java
// SchedulerService
void shouldScheduleSubTasksInTopologicalOrder() { /* A→B, verify A before B */ }
void shouldScheduleHigherPrioritySubTaskFirst() { /* priority 1 before 3 */ }
void shouldSplitSubTaskAcrossDiscreteSlots() { /* 120min sub-task split across non-adjacent 60+60min slots */ }
void shouldReportUnschedulableSubTasks() { /* 5000min sub-task with only 60min slot */ }
void shouldSupportCrossDayScheduling() { /* 22:00-23:30 day1 + 00:00-00:30 day2 = 120min */ }
void shouldDetectCircularDependency() { /* A→B→C→A, reject */ }

// SubTaskService
void shouldPropagateInProgressOnCompletion() { /* B depends on A; complete A → B in-progress */ }
void shouldRevertDependentsOnIncomplete() { /* revert A → B pending */ }
void shouldRecordCustomCompletionTime() { /* supplied time persisted */ }

// TimeBlockService
void shouldRejectOverlappingTimeBlock() { /* 09:00-12:00 exists, 10:00-11:00 rejected */ }
void shouldAcceptAdjacentTimeBlock() { /* 09:00-12:00 exists, 12:00-14:00 accepted */ }
void shouldValidateDurationRange() { /* 09:00-09:10 <15min rejected */ }

// AuthService
void shouldHashPasswordWithBCrypt() { /* stored hash starts with $2 */ }
void shouldRejectInvalidCredentials() { /* wrong password → UnauthorizedException */ }
```

### Integration Tests (server)

`@SpringBootTest @Transactional`: Create task with sub-tasks + dependencies using tempId references → server resolves to real IDs. Reschedule on early completion. Rollback on duration mismatch. Data isolation (User2→User1's task = 403). Reschedule notification.

### Frontend Tests (client, Vitest)

WeekView: renders 7 columns starting Mon, disables prev button at -52, renders sub-task block with status chip. NotificationToast: stays visible ≥5000ms for reschedule, rejects shorter duration.

### E2E Tests

Full flow: create task with tempId deps → create time blocks → generate schedule → verify topo order → complete early → check notification ≥5s → check reschedule. Week nav bounds. Month view count badge + detail drawer. Dependency dialog on delete. Data isolation.

### Performance Tests

```java
void shouldGenerateScheduleWithinTimeLimit() { /* 100 chain-dep sub-tasks + 20 blocks, verify < 2s */ }
void shouldHandleMaxSubTasksWithoutDegradation() { /* 10/50/100/500 sub-tasks, each < 2s */ }
```

### CI/CD: lint (eslint, checkstyle) → test (unit + integration + e2e + coverage≥85%) → build (mvn package, npm build) → deploy (docker → staging smoke tests → production).

---

## Technical Implementation Notes

### Backend (server)
- MyBatis-Plus: `BaseMapper<T>`, `ServiceImpl<M,T>`, `@TableName`/`@TableId`/`@TableField`, `LambdaQueryWrapper`, `MetaObjectHandler` for auto timestamps, `PaginationInnerInterceptor`
- `@Transactional(rollbackFor=Exception.class)` on all write operations
- DTOs: Java records for request/response; never expose entities directly

### Frontend (client)
- Vue 3 `<script setup>`, Pinia, Axios with `withCredentials:true` (browser sends cookies; JS never reads tokens)
- **Token storage: MANDATORY HttpOnly cookies only** — `localStorage`/`sessionStorage` PROHIBITED
- Form validation: Vuelidate or native HTML5, mirrored by `@Valid`
- Design tokens as CSS custom properties in `tokens.css`
- Date utils: `date-fns` (not moment.js)
- Vue `{{ }}` auto-escapes XSS; `v-html` prohibited

### Security Implementation
1. **Password**: BCryptPasswordEncoder wf ≥ 10
2. **Access Token**: JWT (HS256/RS256), claims: `sub`(userId), `username`, `iat`, `exp`; ≤15min; HttpOnly cookie `ACCESS_TOKEN`; never returned in body
3. **Refresh Token**: Opaque 256-bit random, HttpOnly cookie `REFRESH_TOKEN`, ≤7d, single-use (rotated), server-side store with BCrypt hash
4. **JWT Filter**: `OncePerRequestFilter` before `UsernamePasswordAuthenticationFilter`; reads `ACCESS_TOKEN` cookie; `RefreshTokenFilter` transparently refreshes on expiry
5. **Ownership Check**: `SecurityUtils.requireOwner()` or `@PreAuthorize` SpEL on every user-scoped endpoint
6. **CORS**: client origin only, `Access-Control-Allow-Credentials: true`
7. **CSRF**: Double-submit cookie pattern — `XSRF-TOKEN` cookie → `X-XSRF-TOKEN` header on mutating requests; exempt GET/HEAD/OPTIONS
8. **SQL Injection**: Parameterized queries via MyBatis-Plus; no string concatenation

### Build & Run
```bash
# Backend
cd server && mvn spring-boot:run
# Frontend
cd client && npm install && npm run dev
```
