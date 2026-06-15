# Requirements Document

## Introduction

The Smart Task Scheduling System (SmartTask) is a full-stack web application that helps users organize daily tasks based on dependency relationships and available time slots. The system provides intelligent scheduling by analyzing task prerequisites and user's free time blocks, then automatically arranging tasks in an optimal sequence. Users can view their scheduled tasks in both weekly and monthly visualization formats.

## Glossary

- **Task**: A unit of work that needs to be completed, with properties including title, description, estimated duration, priority, and optional dependencies. A task can be divided into sub-tasks.
- **Sub-task**: An atomic unit of work derived from a parent task. Sub-tasks cannot be further divided. Sub-tasks inherit the priority from the parent task (overridable at sub-task level) and serve as the atomic unit for dependency relationships and scheduling.
- **Task Dependency**: A relationship between two sub-tasks where one sub-task (dependent) cannot start until another sub-task (prerequisite) is completed. Dependencies are defined at the sub-task level.
- **Time Block**: A continuous period of free time defined by the user, with start time and end time.
- **Scheduled Task**: A sub-task that has been assigned a specific date and time slot based on dependencies and availability.
- **User**: An individual who creates, manages, and schedules tasks within the system. Each user's data is isolated from other users.
- **Scheduler**: The core algorithm that arranges sub-tasks into available time slots while respecting dependencies.
- **Week View**: A calendar display showing tasks scheduled within a 7-day period.
- **Month View**: A calendar display showing tasks scheduled within a calendar month.

## Requirements

### Requirement 1: Task Management

**User Story:** As a user, I want to create and manage tasks with sub-tasks and dependencies, so that I can organize my work in a logical sequence with fine-grained control.

#### Acceptance Criteria

1. THE Task_Manager SHALL allow users to create tasks with title (max 200 characters), description (max 2000 characters), estimated duration (1-1140 minutes), and priority (1-5).
2. THE Task_Manager SHALL allow users to divide a task into sub-tasks, WHERE each sub-task has its own estimated duration, AND the sum of all sub-task durations SHALL NOT exceed the parent task's estimated duration, with a tolerance of up to 10% above the parent duration for estimation flexibility.
3. THE Task_Manager SHALL enforce that sub-tasks cannot be further divided (sub-tasks are atomic).
4. THE Task_Manager SHALL allow users to specify prerequisite sub-tasks for any sub-task, WHERE dependencies are defined at the sub-task level.
5. WHEN creating sub-task relationships, THE Task_Manager SHALL validate that no circular dependencies exist.
6. WHEN a user attempts to delete a task or sub-task that has dependent sub-tasks, THE Task_Manager SHALL display a confirmation dialog with a warning listing all affected dependent sub-tasks, and offering two options (with option 1 as the default/recommended):
   1. Display a list of all affected dependent sub-tasks, allow the user to directly reassign their prerequisites within the same dialog, and then proceed with deletion; or cancel the deletion entirely.
   2. Automatically remove this task/sub-task as a prerequisite for all dependent sub-tasks (making them 'ready' if no other prerequisites exist), with an additional confirmation step warning the user of the impact.
7. THE Task_Manager SHALL display a list of all tasks with their status (pending, in-progress, completed).
8. THE Task_Manager SHALL display sub-tasks under their parent task with individual status.
9. THE Task_Manager SHALL allow users to mark sub-tasks as completed.
10. WHEN all sub-tasks of a parent task are marked as completed, THE Task_Manager SHALL automatically update the parent task status to completed.
11. WHEN a sub-task is marked as completed, THE Scheduler SHALL change all dependent sub-tasks with all prerequisites completed from 'pending' to 'in-progress'.

### Requirement 2: Time Block Management

**User Story:** As a user, I want to define my available time blocks, so that the system knows when I can schedule tasks.

#### Acceptance Criteria

1. THE Time_Block_Manager SHALL allow users to create recurring weekly time blocks (e.g., every Monday 9:00-12:00) with duration between 15 minutes and 1440 minutes.
2. THE Time_Block_Manager SHALL allow users to create one-time time blocks for specific dates with duration between 15 minutes and 1440 minutes.
3. THE Time_Block_Manager SHALL allow users to edit time block properties (start time, end time, day of week, or date) and SHALL allow users to delete time blocks, AND WHEN a user deletes a time block that has scheduled sub-tasks, THE System SHALL reschedule those sub-tasks to pending status.
4. THE Time_Block_Manager SHALL display all configured time blocks in a weekly overview.
5. WHEN a user creates a time block, IF the time block overlaps with an existing time block on the same day, THEN THE Time_Block_Manager SHALL reject the creation with an error indicating overlap, WHERE overlap is defined as any time period where start_time < existing_end_time AND end_time > existing_start_time.
6. THE Time_Block_Manager SHALL validate that start_time is before end_time and that duration is greater than 0 minutes.

### Requirement 3: Automatic Task Scheduling

**User Story:** As a user, I want the system to automatically arrange sub-tasks in my available time slots, so that I don't have to manually plan my schedule.

#### Acceptance Criteria

1. THE Scheduler SHALL accept a list of pending sub-tasks and available time blocks as input.
2. THE Scheduler SHALL arrange sub-tasks in topological order based on their dependencies.
3. THE Scheduler SHALL assign each sub-task to the earliest available time slot(s) that can accommodate its duration.
4. WHEN no single slot can accommodate the entire sub-task, THE Scheduler SHALL split the sub-task across multiple time slots, WHERE split slots MAY be non-consecutive (discrete/discontinuous scheduling is allowed), AND each split slot SHALL have a minimum duration of 15 minutes. THE Week_View SHALL visually indicate split sub-tasks with a connecting label (e.g., "Task A (1/3)").
5. THE Scheduler SHALL respect sub-task priority by scheduling higher priority sub-tasks first when multiple sub-tasks are ready, WHERE priority is defined as a numeric value where lower numbers indicate higher priority (1 is highest).
6. THE Scheduler SHALL leave unschedulable sub-tasks in a pending queue, AND WHEN a sub-task cannot be scheduled, THE Scheduler SHALL notify the user with a list of unschedulable sub-task names.
7. THE Scheduler SHALL recalculate the schedule when new time blocks are added or existing ones are modified, AND WHEN recalculating, THE Scheduler SHALL NOT modify or reschedule sub-tasks that have already been marked as completed.
8. THE Scheduler SHALL support scheduling sub-tasks across calendar day boundaries when the duration requires it.

### Requirement 4: Week View Visualization

**User Story:** As a user, I want to view my tasks in a weekly calendar format, so that I can see my schedule at a glance.

#### Acceptance Criteria

1. THE Week_View SHALL display a 7-day calendar starting from the current week, with Monday as the first day of each week.
2. THE Week_View SHALL show time slots in 30-minute increments from 00:00 to 23:30, AND scheduled sub-task blocks SHALL have heights proportional to their actual duration in minutes (not rounded to 30-minute increments).
3. THE Week_View SHALL display scheduled sub-tasks as blocks positioned at their scheduled times.
4. THE Week_View SHALL show the sub-task title, duration, parent task title, and dependency status within each sub-task block, where dependency status indicates whether the sub-task has unmet prerequisites (displayed as "blocked") or has all prerequisites completed (displayed as "ready").
5. THE Week_View SHALL allow users to navigate to previous and next weeks, with a maximum navigation range of 52 weeks backward and 52 weeks forward from the current week.
6. THE Week_View SHALL highlight the current day using a distinct background color applied to the entire day column and SHALL display a vertical line indicating the current time position.
7. THE Week_View SHALL display time blocks as shaded regions indicating available periods, using a light background color different from both the sub-task block background and the current day highlight color.

### Requirement 5: Month View Visualization

**User Story:** As a user, I want to view my tasks in a monthly calendar format, so that I can plan ahead.

#### Acceptance Criteria

1. THE Month_View SHALL display a calendar grid with 7 columns representing days of the week and 5 to 6 rows representing weeks.
2. THE Month_View SHALL display all days of the selected month, and shall also display days from the previous month and next month to complete the first and last weeks.
3. THE Month_View SHALL display task count badges on each day that contains scheduled sub-tasks, showing a numeric value up to 99 and "99+" for higher counts.
4. THE Month_View SHALL display task titles within day cells, up to a maximum of 3 titles per cell, ordered by priority.
5. THE Month_View SHALL allow users to navigate to previous and next months.
6. THE Month_View SHALL allow users to click on a day to see a detailed task list in a modal or side panel, displaying task title, sub-task title, scheduled time, duration, and completion status for each sub-task.
7. THE Month_View SHALL highlight days that have scheduled sub-tasks using a visual indicator (background color or border).

### Requirement 6: Task Completion and Rescheduling

**User Story:** As a user, I want to mark sub-tasks as completed and have dependent sub-tasks automatically rescheduled if needed, so that my schedule stays accurate.

#### Acceptance Criteria

1. WHEN a user marks a sub-task as completed, THE System SHALL update the sub-task status to completed.
2. WHEN a user marks a sub-task as completed, THE System SHALL record the completion timestamp, defaulting to the current system time.
3. THE System SHALL provide an optional input field allowing the user to manually specify or modify the actual completion time when marking a sub-task as completed, AND THE System SHALL validate that the specified completion time is not later than the current system time.
4. WHEN a user marks a sub-task as completed AND the completion time is before the sub-task's original scheduled end time, THE Scheduler SHALL attempt to reschedule pending dependent sub-tasks to the earliest available time slots that start at or after the new completion time.
5. WHEN a user marks a sub-task as completed AND no earlier time slots exist for dependent sub-tasks, THEN THE Scheduler SHALL maintain the original schedule for those sub-tasks AND shall notify the user that no rescheduling was possible.
6. WHEN a user marks a sub-task as incomplete (reverting completion), THE System SHALL update the sub-task status to pending AND shall set all dependent sub-tasks with no other pending prerequisites to pending status.
7. THE System SHALL display a notification message when sub-tasks are automatically rescheduled, AND the notification SHALL remain visible for at least 5 seconds.

### Requirement 7: Data Persistence

**User Story:** As a user, I want my tasks and schedules to persist across sessions, so that I can access them later.

#### Acceptance Criteria

1. WHEN a user creates or modifies a task or sub-task, THE Data_Layer SHALL save the data to the database within 500 milliseconds for single operations.
2. WHEN a user creates or modifies a time block, THE Data_Layer SHALL save the time block to the database within 500 milliseconds for single operations.
3. WHEN the scheduler assigns sub-tasks to time slots, THE Data_Layer SHALL save the scheduled assignments within 500 milliseconds for single assignments, AND within 2 seconds for batch scheduling operations involving multiple sub-tasks.
4. THE Data_Layer SHALL use database transactions to ensure data consistency, AND WHEN a transaction fails, THE Data_Layer SHALL rollback all changes AND notify the user of the failure.
5. THE Data_Layer SHALL create indexes on user_id, scheduled_date, and task_status columns during database initialization.

### Requirement 8: User Authentication and Security

**User Story:** As a user, I want secure authentication and data isolation, so that my tasks and schedules are protected and only accessible by me.

#### Acceptance Criteria

1. THE System SHALL allow users to register a new account with a unique username/email and password.
2. THE System SHALL allow users to log in with their credentials and receive an authentication token.
3. THE System SHALL store all passwords using a strong cryptographic hashing algorithm (BCrypt with appropriate work factor).
4. THE System SHALL use JWT (JSON Web Token) or secure session-based mechanism for API authentication.
5. ALL API endpoints SHALL validate the authentication token and reject unauthenticated requests with 401 Unauthorized, and reject unauthorized cross-user access with 403 Forbidden.
6. THE System SHALL enforce data isolation by verifying that the authenticated user_id matches the owner of any requested resource.
7. WHEN a user attempts to access or modify another user's data, THE System SHALL reject the request with a 403 Forbidden response.
8. THE System SHALL implement protection against common security vulnerabilities including SQL injection, XSS, and CSRF.

## Technical Implementation Notes

### Backend (Java)

- Use Spring Boot for REST API development
- Implement Controller-Service-Repository pattern
- Use MyBatis-Plus for database operations
- Implement proper exception handling with @ControllerAdvice
- Use DTOs for API request/response objects
- Implement Spring Security for authentication and authorization
- Use BCryptPasswordEncoder for password hashing
- Implement JWT filter for token-based authentication

### Database (MySQL)

- Normalized schema design (3NF)
- Foreign key constraints for referential integrity
- Index on user_id for multi-user support and data isolation
- Index on scheduled_date for calendar queries
- Index on task_status for filtering
- Add parent_task_id column to support task/sub-task hierarchy
- Add completion_time column to track actual completion timestamps

### Frontend (Vue.js)

- Use Vue 3 with Composition API
- Implement component-based architecture
- Use Vue Router for navigation between views
- Use Axios for API calls with authentication interceptor
- Implement responsive design for week/month views
- Implement login/register pages with form validation
- Store JWT token securely (e.g., HttpOnly cookie or secure storage)
- Add optional completion time input in task completion UI
- Add confirmation dialog for task deletion with dependency handling options

### Requirement 9: Chinese Localization

**User Story:** As a Chinese-speaking user, I want the entire user interface to be in Chinese, so that I can use the system in my native language.

#### Acceptance Criteria

1. THE System SHALL display all UI text in Chinese for the following views: Login, Register, Dashboard, Tasks, Time Blocks, Week View, Month View, and Dependency Dialog.
2. WHEN the user navigates to any page, ALL visible labels, buttons, placeholders, error messages, and status indicators SHALL be in Chinese.
3. THE System SHALL keep all functionality, layout, CSS styles, and component logic unchanged after localization.
4. Brand name "SmartTask" SHALL remain in English.
5. WHEN localization is complete, THE System SHALL pass all existing frontend tests (with test assertions updated to match Chinese text where applicable).

## Non-Functional Requirements

- THE System SHALL support response times under 2 seconds for schedule generation
- THE System SHALL support response times under 500 milliseconds for all CRUD operations
- THE System SHALL handle up to 5000 tasks per user with page load times under 2 seconds and CRUD response times under 500 milliseconds
- THE System SHALL display appropriate error messages for validation failures
- THE System SHALL validate all user inputs on both frontend and backend
- THE System SHALL support concurrent multi-user access with proper data isolation