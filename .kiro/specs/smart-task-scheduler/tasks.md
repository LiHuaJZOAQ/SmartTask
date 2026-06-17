# Implementation Plan: SmartTask Scheduler — Full-Stack Development

## Task Dependency Graph

```json
{
  "waves": [
    {
      "id": 1,
      "name": "Foundation",
      "tasks": ["T1.1", "T1.2", "T1.3", "T1.4", "T1.5", "T1.6"],
      "description": "Project scaffolding, database schema, user auth, JWT token flow"
    },
    {
      "id": 2,
      "name": "Core Domain",
      "tasks": ["T2.1", "T2.2", "T2.3", "T2.4", "T2.5", "T2.6"],
      "description": "Task/sub-task CRUD, dependency management, time blocks, scheduler engine, rescheduling"
    },
    {
      "id": 3,
      "name": "API & Security",
      "tasks": ["T3.1", "T3.2", "T3.3", "T3.4", "T3.5", "T3.6"],
      "description": "REST endpoints, global exception handler, JWT filter, ownership, CSRF, CORS"
    },
    {
      "id": 4,
      "name": "Frontend",
      "tasks": ["T4.1", "T4.2", "T4.3", "T4.4", "T4.5", "T4.6", "T4.7", "T4.8"],
      "description": "Pinia stores, auth views, task views, time block views, week/month calendar, toast, dependency dialog"
    },
    {
      "id": 5,
      "name": "Testing & Polish",
      "tasks": ["T5.1", "T5.2", "T5.3", "T5.4", "T5.5"],
      "description": "Unit tests, integration tests, E2E tests, CI/CD pipeline"
    }
  ],
  "dependencies": [
    { "from": "Wave 1", "to": "Wave 2" },
    { "from": "Wave 2", "to": "Wave 3" },
    { "from": "Wave 3", "to": "Wave 4" },
    { "from": "Wave 4", "to": "Wave 5" },
    { "from": "T1.1", "to": "T1.3" },
    { "from": "T1.3", "to": "T1.4" },
    { "from": "T1.4", "to": "T1.5" },
    { "from": "T1.5", "to": "T1.6" },
    { "from": "T1.4", "to": "T2.1" },
    { "from": "T2.1", "to": "T2.2" },
    { "from": "T2.2", "to": "T2.3" },
    { "from": "T1.4", "to": "T2.4" },
    { "from": "T2.3", "to": "T2.5" },
    { "from": "T2.4", "to": "T2.5" },
    { "from": "T2.5", "to": "T2.6" },
    { "from": "T1.6", "to": "T3.1" },
    { "from": "T2.1", "to": "T3.2" },
    { "from": "T2.4", "to": "T3.3" },
    { "from": "T2.5", "to": "T3.4" },
    { "from": "T3.1", "to": "T3.5" },
    { "from": "T1.6", "to": "T3.6" },
    { "from": "T1.2", "to": "T4.1" },
    { "from": "T4.1", "to": "T4.2" },
    { "from": "T4.1", "to": "T4.3" },
    { "from": "T4.1", "to": "T4.4" },
    { "from": "T4.1", "to": "T4.5" },
    { "from": "T4.1", "to": "T4.6" },
    { "from": "T4.1", "to": "T4.7" },
    { "from": "T4.3", "to": "T4.8" },
    { "from": "T3.5", "to": "T5.1" },
    { "from": "T4.8", "to": "T5.2" },
    { "from": "T5.1", "to": "T5.3" },
    { "from": "T5.2", "to": "T5.4" },
    { "from": "T5.3", "to": "T5.4" },
    { "from": "T5.4", "to": "T5.5" }
  ]
}
```

```mermaid
flowchart TD
    subgraph Phase1["Phase 1: Foundation"]
        P1A[Setup server project] --> P1B[Database schema]
        P1B --> P1C[User entity & mapper]
        P1C --> P1D[Auth service]
        P1D --> P1E[JWT + Refresh Token flow]
    end

    subgraph Phase2["Phase 2: Core Domain"]
        P2A[Task CRUD service] --> P2B[Sub-task CRUD service]
        P2B --> P2C[Dependency management + cycle detection]
        P2C --> P2D[Time block CRUD + overlap validation]
        P2B --> P2E[Scheduler engine]
        P2D --> P2E
        P2E --> P2F[Rescheduling logic]
    end

    subgraph Phase3["Phase 3: API & Security"]
        P3A[REST endpoints] --> P3B[Global exception handler]
        P1E --> P3C[Security layer: JWT filter, ownership, CSRF, CORS]
        P3A --> P3C
    end

    subgraph Phase4["Phase 4: Frontend"]
        P4A[Setup client project] --> P4B[Auth views]
        P4A --> P4C[Pinia stores + Axios interceptor]
        P4C --> P4D[Task management views]
        P4C --> P4E[Time block views]
        P4C --> P4F[Week view calendar]
        P4C --> P4G[Month view calendar]
        P4C --> P4H[Notification toast]
        P4C --> P4I[Dependency dialog]
    end

    subgraph Phase5["Phase 5: Testing & Polish"]
        P5A[Unit tests] --> P5B[Integration tests]
        P5B --> P5C[E2E tests]
        P5C --> P5D[CI/CD pipeline]
    end

    Phase1 --> Phase2 --> Phase3 --> Phase4 --> Phase5
```

## Overview

This plan covers 5 phases with 28 tasks to implement the SmartTask scheduling system. The backend (Spring Boot + MyBatis-Plus + MySQL) and frontend (Vue 3) are built in parallel within each phase where possible. Each task references the relevant Requirements (R) and Design Properties (P) from the spec documents.

## Tasks

### Phase 1: Foundation

#### T1.1 — Initialize Spring Boot server project
- **Status**: Completed
- **Priority**: High
- **Dependencies**: None
- **Estimate**: 1h
- **References**: Design §Tech Stack
- **Description**: Create `server/` directory with Spring Boot 3.x, Spring Web, Spring Security, MyBatis-Plus 3.5.x, MySQL driver, jjwt. Configure `application.yml` with datasource, server port, MyBatis-Plus settings.
- **Acceptance**: `mvn spring-boot:run` starts without errors

#### T1.2 — Initialize Vue 3 client project
- **Status**: Completed
- **Priority**: High
- **Dependencies**: None
- **Estimate**: 1h
- **References**: Design §Tech Stack
- **Description**: Create `client/` directory with Vite + Vue 3. Install Pinia, Vue Router 4, Axios, date-fns. Set up `vite.config.js` with proxy to backend. Create directory structure per project layout.
- **Acceptance**: `npm run dev` starts without errors

#### T1.3 — Create database schema (migrations)
- **Status**: Completed
- **Priority**: High
- **Dependencies**: T1.1
- **Estimate**: 2h
- **References**: Design §Database Schema; R7.5; P20
- **Description**: Create `users`, `refresh_tokens`, `tasks`, `sub_tasks`, `sub_task_dependencies`, `time_blocks`, `scheduled_sub_tasks` tables per DDL. Add FK constraints, indexes (`user_id`, `scheduled_date`, `status`), and CHECK constraints.
- **Acceptance**: All tables created with correct columns, FKs, and indexes

#### T1.4 — User entity, mapper, and DTOs
- **Status**: Completed
- **Priority**: High
- **Dependencies**: T1.3
- **Estimate**: 1h
- **References**: Design §Data Models, §DTOs
- **Description**: Create `User` entity with MyBatis-Plus annotations (`@TableName`, `@TableId`). Create `UserMapper extends BaseMapper<User>`. Create `UserDTO`, `RegisterRequest`, `LoginRequest`, `AuthResponse` records. Implement `MetaObjectHandler` for auto timestamps.
- **Acceptance**: UserMapper CRUD operations work against database

#### T1.5 — Auth service: register and login
- **Status**: Completed
- **Priority**: High
- **Dependencies**: T1.4
- **Estimate**: 3h
- **References**: R8.1-R8.3; Design §AuthService; P21
- **Description**: Implement `AuthService.register()` with password strength validation (8-100ch, upper+lower+digit+special, != username/email), BCryptPasswordEncoder (wf≥10). Implement `AuthService.login()` with credential validation. Both return `AuthResponse` with user DTO.
- **Acceptance**: Register rejects weak passwords with `WEAK_PASSWORD`. Login rejects invalid creds with `INVALID_CREDENTIALS`.

#### T1.6 — JWT + Refresh Token flow
- **Status**: Completed
- **Priority**: High
- **Dependencies**: T1.5
- **Estimate**: 3h
- **References**: Design §Security; P15
- **Description**: Implement JWT access token (HS256, ≤15min, claims: sub/userId/username/iat/exp). Implement opaque refresh token (256-bit random, ≤7d, single-use, BCrypt hashed in `refresh_tokens` table). `POST /api/auth/refresh` validates, revokes old, issues new pair. Set both as HttpOnly cookies (`ACCESS_TOKEN`, `REFRESH_TOKEN`).
- **Acceptance**: Login sets two HttpOnly cookies. Refresh rotates tokens. Expired access token auto-refreshes if valid refresh present.

### Phase 2: Core Domain

#### T2.1 — Task entity, mapper, and service
- **Status**: Completed
- **Priority**: High
- **Dependencies**: T1.4
- **Estimate**: 3h
- **References**: R1.1, R1.7, R1.10; Design §TaskService
- **Description**: Create `Task` entity, `TaskMapper`, `TaskService` interface + implementation (extends `ServiceImpl`). Implement `createTask` with sub-task duration sum validation (≤ parent × 1.1), `updateTask`, `deleteTask`, `getAllTasks`, `getTaskById`. Parent status auto-updates to completed when all sub-tasks completed. `@Transactional(rollbackFor=Exception.class)`.
- **Acceptance**: Full task CRUD works. Parent status propagates from sub-tasks.

#### T2.2 — Sub-task entity, mapper, and service
- **Status**: Completed
- **Priority**: High
- **Dependencies**: T2.1
- **Estimate**: 2h
- **References**: R1.3, R1.7-R1.9, R1.11; Design §SubTaskService
- **Description**: Create `SubTask` entity, `SubTaskMapper`, `SubTaskService`. Implement `markCompleted` (optional completion time, propagates to dependents), `markIncomplete` (reverts dependents). Sub-tasks are atomic (cannot be further divided).
- **Acceptance**: Marking sub-task complete updates dependent statuses. Reverting propagates correctly.

#### T2.3 — Dependency management with cycle detection
- **Status**: Completed
- **Priority**: High
- **Dependencies**: T2.2
- **Estimate**: 2h
- **References**: R1.4-R1.5; Design §Property 1; P1
- **Description**: Implement `addDependency`, `removeDependency` in `SubTaskService`. DFS-based cycle detection in `validateNoCircularDependency`. Dependencies are at sub-task level only.
- **Acceptance**: Adding circular dependency raises `CIRCULAR_DEPENDENCY`. Self-dependency raises `SELF_DEPENDENCY`.

#### T2.4 — Time block entity, mapper, and service
- **Status**: Completed
- **Priority**: High
- **Dependencies**: T1.4
- **Estimate**: 3h
- **References**: R2.1-R2.6; Design §TimeBlockService; P10-P11
- **Description**: Create `TimeBlock` entity, `TimeBlockMapper`, `TimeBlockService`. Implement recurring (dayOfWeek) and one-time (date) create. Implement `validateNoOverlap` (checks both directions: recurring vs one-time within 12-month window. Duration 15-1440 min at app layer. `getWeeklyOverview`.
- **Acceptance**: Overlapping blocks rejected with `TIME_BLOCK_OVERLAP` (409). Adjacent blocks allowed.

#### T2.5 — Scheduler engine
- **Status**: Completed
- **Priority**: High
- **Dependencies**: T2.3, T2.4
- **Estimate**: 6h
- **References**: R3.1-R3.8; Design §SchedulerService, §Scheduler Algorithm; P2-P9, P16
- **Description**: Implement `SchedulerService.generateSchedule()`:
  1. Load pending sub-tasks and time blocks for user
  2. Build adjacency graph; Kahn topological sort
  3. Initialize ready queue sorted by priority ASC then id
  4. Expand time blocks into continuous intervals (84-day window)
  5. Greedy assignment: for each slot, poll ready queue to find first fitting sub-task, assign partial via `assignOrAppend`, remove when fully scheduled, add dependents whose all prereqs are completed
  6. Unschedulable sub-tasks collected in `unschedulableSubTaskNames`
  7. Persist all `ScheduledSubTask` rows in `@Transactional`
- **Acceptance**: Sub-tasks scheduled in topological order, priority respected, split across discrete slots if needed. Unschedulable sub-tasks reported.

#### T2.6 — Rescheduling logic
- **Status**: Completed
- **Priority**: Medium
- **Dependencies**: T2.5
- **Estimate**: 3h
- **References**: R6.4-R6.7; Design §Property 12, Property 17; P12, P17
- **Description**: Implement `rescheduleAfterCompletion` (if completed before scheduled end, attempt earlier slots for dependents starting at completion time; else maintain + notify). Implement `rescheduleAfterTimeBlockChange` (recalculate but preserve completed sub-tasks). Return `ScheduleResultDTO` with `rescheduled=true` and `notificationMessage` when changes occur.
- **Acceptance**: Early completion reschedules dependents. Time block change triggers recalculation. Notification message returned.

### Phase 3: API & Security

#### T3.1 — Auth REST endpoints
- **Status**: Completed
- **Priority**: High
- **Dependencies**: T1.6
- **Estimate**: 2h
- **References**: Design §Auth Endpoints
- **Description**: Implement `AuthController` with `POST /api/auth/register|login|refresh|logout` and `GET /api/auth/me`. All endpoints set/clear HttpOnly cookies. Logout revokes refresh token.
- **Acceptance**: Registration and login set cookies. Refresh returns 204 with new cookies. Logout clears cookies.

#### T3.2 — Task REST endpoints
- **Status**: Completed
- **Priority**: High
- **Dependencies**: T2.1-T2.3
- **Estimate**: 2h
- **References**: Design §Task Endpoints
- **Description**: Implement `TaskController` and `SubTaskController` with all task/sub-task CRUD endpoints. Includes dependency management, complete/incomplete actions. Validate ownership via `SecurityUtils.requireOwner()`.
- **Acceptance**: All endpoints functional with proper ownership checks.

#### T3.3 — Time block REST endpoints
- **Status**: Completed
- **Priority**: High
- **Dependencies**: T2.4
- **Estimate**: 1h
- **References**: Design §Time Block Endpoints
- **Description**: Implement `TimeBlockController` with recurring/one-time create, update, delete, list, weekly overview.
- **Acceptance**: All endpoints functional with overlap validation.

#### T3.4 — Schedule REST endpoints
- **Status**: Completed
- **Priority**: High
- **Dependencies**: T2.5-T2.6
- **Estimate**: 1h
- **References**: Design §Schedule Endpoints
- **Description**: Implement `ScheduleController` with generate, get-in-range, get-unschedulable endpoints.
- **Acceptance**: Schedule generation returns scheduled + unschedulable sub-tasks.

#### T3.5 — Global exception handler
- **Status**: Completed
- **Priority**: High
- **Dependencies**: T3.1
- **Estimate**: 1h
- **References**: Design §Global Exception Handler, §Error Handling
- **Description**: Implement `@RestControllerAdvice` with handlers for each exception type (`ValidationException`, `ResourceNotFoundException`, `CircularDependencyException`, `TimeBlockOverlapException`, `UnauthorizedException`, `ForbiddenException`, `DeletionCancelledException`, `WeakPasswordException`, `DataAccessException`). All return `ErrorResponse(errorCode, message, timestamp)`.
- **Acceptance**: Each error scenario returns correct HTTP status and error code.

#### T3.6 — Security layer: JWT filter, ownership, CSRF, CORS
- **Status**: Completed
- **Priority**: High
- **Dependencies**: T1.6
- **Estimate**: 3h
- **References**: Design §Security Implementation; P15
- **Description**: Implement `OncePerRequestFilter` that reads `ACCESS_TOKEN` cookie (not Authorization header), validates JWT, populates `SecurityContext`. `RefreshTokenFilter` for transparent access-token refresh. Ownership check via `SecurityUtils.requireOwner()` or `@PreAuthorize` SpEL. CSRF double-submit cookie pattern. CORS config for client origin with credentials.
- **Acceptance**: Unauthenticated requests return 401. Cross-user access returns 403. CSRF mismatch returns 403. CORS preflight succeeds.

### Phase 4: Frontend

#### T4.1 — Pinia stores + Axios interceptor
- **Status**: Completed
- **Priority**: High
- **Dependencies**: T1.2
- **Estimate**: 2h
- **References**: Design §Frontend Implementation
- **Description**: Create Pinia stores: `authStore` (login/register/logout/token state), `taskStore` (task list, CRUD), `timeBlockStore`, `scheduleStore`. Axios instance with `withCredentials:true`. Response interceptor handles 401 → redirect to login. CSRF interceptor reads `XSRF-TOKEN` cookie → `X-XSRF-TOKEN` header on mutating requests.
- **Acceptance**: Stores manage state correctly. 401 triggers logout redirect.

#### T4.2 — Auth views (login/register)
- **Status**: Completed
- **Priority**: High
- **Dependencies**: T4.1
- **Estimate**: 2h
- **References**: Design §AuthView; Design System §auth-hero-band
- **Description**: Login and Register pages with 6/6 split layout (form left, illustration right). Form validation (email format, password strength hints). On success, redirect to dashboard. Error messages from server displayed inline.
- **Acceptance**: Login and register flows work end-to-end. Validation errors displayed.

#### T4.3 — Task management views
- **Status**: Completed
- **Priority**: High
- **Dependencies**: T4.1, T4.8
- **Estimate**: 4h
- **References**: Design §TaskView; Design System §task-card, §subtask-row
- **Description**: Task list page with `task-card` components. Task create/edit form with dynamic sub-task list (add/remove rows) and dependency selector using tempId references. Task detail page with sub-task list, status chips, complete/incomplete buttons with optional completion time input. Delete button opens `DependencyDialog` when dependents exist.
- **Acceptance**: Full task CRUD with sub-tasks and dependencies. Delete dialog works with dependents.

#### T4.4 — Time block management views
- **Status**: Completed
- **Priority**: High
- **Dependencies**: T4.1
- **Estimate**: 2h
- **References**: Design §TimeBlockView; Design System §timeblock-card
- **Description**: Time block list showing `timeblock-card` components. Create form with type toggle (recurring/one-time), day-of-week picker, date picker, time pickers. Display weekly overview. Overlap errors shown inline.
- **Acceptance**: Time block CRUD works. Overlap errors displayed.

#### T4.5 — Week view calendar
- **Status**: Completed
- **Priority**: High
- **Dependencies**: T4.1
- **Estimate**: 6h
- **References**: R4.1-R4.7; Design §WeekView; Design System §week-view-container, §subtask-block-on-week; P23-P24
- **Description**: Dark navy 7-day calendar grid with 90px time-ruler (00:00-23:30, 30-min increments). Coral sub-task blocks with title+duration+dependency status. Current day highlighted column + coral time line (re-evaluated every 60s). Time blocks as shaded regions. Navigation arrows with ±52 week boundary (buttons disabled at limit, `WeekNavigationOutOfBoundsError` thrown programmatically).
- **Acceptance**: Week renders correctly. Navigation bounded at ±52. Current day highlighted.

#### T4.6 — Month view calendar
- **Status**: Completed
- **Priority**: High
- **Dependencies**: T4.1
- **Estimate**: 4h
- **References**: R5.1-R5.7; Design §MonthView; Design System §month-view-container, §day-cell-with-tasks; P25-P26
- **Description**: Cream 7-column grid (Mon-Sun), 5-6 rows. Padding days from prev/next month. Task count badges (≤99/"99+"). Max 3 task titles per cell ordered by priority. Days with tasks highlighted. Click day → `day-detail-drawer` with sub-task list (title, time, duration, status).
- **Acceptance**: Month renders correctly. Day detail drawer works.

#### T4.7 — Notification toast component
- **Status**: Completed
- **Priority**: Medium
- **Dependencies**: T4.1
- **Estimate**: 1h
- **References**: R6.7; Design §NotificationToast; Design System §notification-toast
- **Description**: Top-right floating notification. Types: success, error, warning, info, reschedule. Reschedule notifications forced to ≥5000ms (shorter duration throws `RescheduleDurationViolation`). Auto-dismiss after duration. Error handler maps server error codes to user-friendly messages.
- **Acceptance**: Reschedule notifications stay visible ≥5s. Shorter durations rejected.

#### T4.8 — Dependency dialog component
- **Status**: Completed
- **Priority**: Medium
- **Dependencies**: T4.3
- **Estimate**: 2h
- **References**: R1.6; Design §DependencyDialog, §Delete-Strategy Resolution; P18
- **Description**: Modal dialog triggered on task/sub-task deletion when dependents exist. Stage 1: choice between "Reassign prerequisites" (recommended default) and "Remove as prerequisite" (with warning). Stage 2: per-sub-task multi-select for new prerequisites (candidates pre-filtered to avoid cycles by server). Cancel returns to previous state. Confirmation sends `DeleteOptions` payload.
- **Acceptance**: Dialog appears with dependents. Reassignment works. CANCEL returns 409.

### Phase 5: Testing & Polish

#### T5.1 — Server unit tests
- **Status**: Completed
- **Priority**: High
- **Dependencies**: T3.5
- **Estimate**: 6h
- **References**: Design §Unit Tests (server)
- **Description**: 80-100 unit tests covering: SchedulerService (topo order, priority, split, cross-day, unschedulable, cycle detection), SubTaskService (status propagation, revert, custom completion time), TimeBlockService (overlap reject, adjacent accept, duration validation), AuthService (BCrypt hashing, invalid credentials), delete strategy resolution. Coverage target: scheduler 95%, dependency validation 100%, service 90%.
- **Acceptance**: All unit tests pass. Coverage thresholds met.
- **Progress**: Test files created — `AuthServiceTest.java`, `TaskServiceTest.java`, `SubTaskServiceTest.java`, `TimeBlockServiceTest.java`, `SchedulerServiceTest.java`. Pending Maven test run and fix.
- **Lombok removal**: All 27 files using Lombok (`@Data`, `@RequiredArgsConstructor`, `@NoArgsConstructor`, `@AllArgsConstructor`) rewritten with explicit getters/setters/constructors (JDK 23 incompatible with Lombok 1.18.30). Added `maven-compiler-plugin` `<source>17</source><target>17</target>` to fix IntelliJ "不支持发行版本 5" error.
- **Compilation**: Clean — 56 source + 5 test files compile with 0 errors.
- **Test run**: 82 tests executed, **82 pass / 0 fail / 0 error / 0 skip**.
- **Fixes applied**: (1) BCrypt mock → real BCryptPasswordEncoder(wf=4) to avoid Java 23 + Byte Buddy incompatibility; (2) `removeIf` on immutable `List.of()` → wrap in `new ArrayList<>()`; (3) `dependencyMapper.selectList` stubs reordered to sequential `thenReturn` matching per-sub-task; (4) `selectList(null)` unnecessary stubs removed; (5) overlap detection for cross-type (recurring↔one-time) fixed — swapped `existing.getDate()`/`date` and `dayOfWeek` refs; (6) unschedulable detection extended to partially-scheduled sub-tasks via `getRemainingDuration` check; (7) password length test boundary corrected; (8) `duplicateEmail` mock uses `thenReturn(false, true)`.

#### T5.2 — Frontend unit tests
- **Status**: Completed
- **Priority**: Medium
- **Dependencies**: T4.8
- **Estimate**: 3h
- **References**: Design §Frontend Unit Tests
- **Description**: Vitest tests for WeekView (7 columns, Mon start, -52 nav bound, sub-task block rendering), MonthView (grid structure, count badge, detail drawer), NotificationToast (≥5000ms reschedule, shorter rejection), DependencyDialog (stage transitions). Coverage target: 80%.
- **Acceptance**: All frontend tests pass.
- **Progress**: **41/41 tests passing** (5 test files). Fixes applied: `DependencyDialog.vue` — added `{ immediate: true }` to modelValue watcher; `DependencyDialog.test.js` — added Teleport stub to prevent content from rendering outside wrapper.

#### T5.3 — Integration tests
- **Status**: Completed
- **Priority**: Medium
- **Dependencies**: T5.1
- **Estimate**: 3h
- **References**: Design §Integration Tests
- **Description**: `@SpringBootTest @Transactional` integration tests: create task with tempId deps → server resolves real IDs; reschedule on early completion; rollback on duration mismatch; data isolation (404 for cross-user access); reschedule triggered.
- **Acceptance**: All integration tests pass.
- **Progress**: 5/5 tests passing. Test file `SmartTaskIntegrationTest.java` covers: auth register+login flow, tempId dependency resolution with real IDs, duration mismatch validation (400), cross-user data isolation (404), and early completion→reschedule flow. Side fix: added `@Autowired` to `AuthServiceImpl` constructor to fix Spring Boot context loading (missing because Lombok `@RequiredArgsConstructor` was removed during Lombok purge).

#### T5.4 — E2E tests
- **Status**: Pending
- **Priority**: Medium
- **Dependencies**: T5.2, T5.3
- **Estimate**: 4h
- **References**: Design §E2E Tests
- **Description**: End-to-end tests: full flow (create task with deps → time blocks → generate schedule → verify topo order → early complete → notification ≥5s → reschedule), week nav bounds, month view count badge + detail drawer, dependency dialog on delete, data isolation.
- **Acceptance**: All E2E tests pass.

#### T5.5 — CI/CD pipeline
- **Status**: Pending
- **Priority**: Low
- **Dependencies**: T5.4
- **Estimate**: 2h
- **References**: Design §CI/CD Pipeline
- **Description**: Configure pipeline stages: lint (eslint + checkstyle), test (unit + integration + e2e + coverage ≥85%), build (mvn package + npm build), deploy (docker → staging smoke → production).
- **Acceptance**: Pipeline runs cleanly on push.

#### T5.6 — UI 中文化
- **Status**: Completed
- **Priority**: Medium
- **Dependencies**: T4.8
- **Estimate**: 2h
- **References**: Design §Design System
- **Description**: 将所有前端页面的英文展示文本替换为中文。涉及 8 个 `.vue` 文件（LoginView、RegisterView、DashboardView、TasksView、TimeBlocksView、WeekView、MonthView、DependencyDialog）。仅替换 template 中的展示文本，不修改组件逻辑、CSS、HTML 结构。需同步更新测试文件中断言的英文字符串。
- **Acceptance**: 所有页面 UI 文本为中文，测试通过。

## Notes

- **TempId resolution**: The server resolves client-generated UUID v4 `tempId` → real `sub_task_id` inside the `createTask` transaction. All `SubTaskDependencyInput` references use `tempId` (not array indices) to avoid shift bugs when sub-tasks are reordered client-side.
- **Token storage**: JWT and refresh tokens are HttpOnly cookies only. `localStorage` and `sessionStorage` are prohibited for token storage. Axios uses `withCredentials: true` and the browser attaches cookies automatically.
- **Authentication flow**: Access token (≤15min) + refresh token (≤7d, single-use, rotated). A `RefreshTokenFilter` transparently issues a new pair when the access token expires but a valid refresh token exists.
- **Ownership**: All user-scoped data includes a denormalized `user_id` column so ownership checks do not require JOINs.
- **Scheduler window**: Default scheduling window is 84 days (12 weeks) starting from the current date. This is a configuration constant in `SchedulerService`.
- **Split sub-tasks**: `scheduled_sub_tasks` has no UNIQUE constraint on `sub_task_id` — a single sub-task can occupy multiple rows when split across discrete or cross-day slots. Split fragments are labeled in Week View as "Task A (1/3)".
