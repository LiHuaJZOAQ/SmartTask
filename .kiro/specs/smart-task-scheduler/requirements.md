# Requirements Document

## Introduction

The Smart Task Scheduling System is a full-stack web application that helps users organize daily tasks based on dependency relationships and available time slots. The system provides intelligent scheduling by analyzing task prerequisites and user's free time blocks, then automatically arranging tasks in an optimal sequence. Users can view their scheduled tasks in both weekly and monthly visualization formats.

## Glossary

- **Task**: A unit of work that needs to be completed, with properties including title, description, estimated duration, priority, and optional dependencies
- **Task Dependency**: A relationship between two tasks where one task (dependent) cannot start until another task (prerequisite) is completed
- **Time Block**: A continuous period of free time defined by the user, with start time and end time
- **Scheduled Task**: A task that has been assigned a specific date and time slot based on dependencies and availability
- **User**: An individual who creates, manages, and schedules tasks within the system
- **Scheduler**: The core algorithm that arranges tasks into available time slots while respecting dependencies
- **Week View**: A calendar display showing tasks scheduled within a 7-day period
- **Month View**: A calendar display showing tasks scheduled within a calendar month

## Requirements

### Requirement 1: Task Management

**User Story:** As a user, I want to create and manage tasks with dependencies, so that I can organize my work in a logical sequence.

#### Acceptance Criteria

1. THE Task_Manager SHALL allow users to create tasks with title (max 200 characters), description (max 2000 characters), estimated duration (1-480 minutes), and priority (1-5)
2. THE Task_Manager SHALL allow users to specify prerequisite tasks for any task
3. WHEN creating task relationships, THE Task_Manager SHALL validate that no circular dependencies exist
4. THE Task_Manager SHALL display a list of all tasks with their status (pending, in-progress, completed)
5. THE Task_Manager SHALL allow users to mark tasks as completed
6. WHEN a task is marked as completed, THE Scheduler SHALL change all dependent tasks with all prerequisites completed from 'pending' to 'in-progress'

### Requirement 2: Time Block Management

**User Story:** As a user, I want to define my available time blocks, so that the system knows when I can schedule tasks.

#### Acceptance Criteria

1. THE Time_Block_Manager SHALL allow users to create recurring weekly time blocks (e.g., every Monday 9:00-12:00) with duration between 15 minutes and 1440 minutes
2. THE Time_Block_Manager SHALL allow users to create one-time time blocks for specific dates with duration between 15 minutes and 1440 minutes
3. THE Time_Block_Manager SHALL allow users to edit time block properties (start time, end time, day of week, or date) and SHALL allow users to delete time blocks, AND WHEN a user deletes a time block that has scheduled tasks, THE System SHALL reschedule those tasks to pending status
4. THE Time_Block_Manager SHALL display all configured time blocks in a weekly overview
5. WHEN a user creates a time block, IF the time block overlaps with an existing time block on the same day, THEN THE Time_Block_Manager SHALL reject the creation with an error indicating overlap, WHERE overlap is defined as any time period where start_time < existing_end_time AND end_time > existing_start_time
6. THE Time_Block_Manager SHALL validate that start_time is before end_time and that duration is greater than 0 minutes

### Requirement 3: Automatic Task Scheduling

**User Story:** As a user, I want the system to automatically arrange tasks in my available time slots, so that I don't have to manually plan my schedule.

#### Acceptance Criteria

1. THE Scheduler SHALL accept a list of pending tasks and available time blocks as input
2. THE Scheduler SHALL arrange tasks in topological order based on their dependencies
3. THE Scheduler SHALL assign each task to the earliest available time slot that can accommodate its duration, AND WHEN no single slot can accommodate the entire task, THE Scheduler SHALL split the task across consecutive slots
4. THE Scheduler SHALL split tasks across consecutive time slots when a single slot is insufficient, WHERE consecutive slots are defined as slots with no gap between end of one slot and start of the next
5. THE Scheduler SHALL respect task priority by scheduling higher priority tasks first when multiple tasks are ready, WHERE priority is defined as a numeric value where lower numbers indicate higher priority (1 is highest)
6. THE Scheduler SHALL leave unschedulable tasks in a pending queue, AND WHEN a task cannot be scheduled, THE Scheduler SHALL notify the user with a list of unschedulable task names
7. THE Scheduler SHALL recalculate the schedule when new time blocks are added or existing ones are modified

### Requirement 4: Week View Visualization

**User Story:** As a user, I want to view my tasks in a weekly calendar format, so that I can see my schedule at a glance.

#### Acceptance Criteria

1. THE Week_View SHALL display a 7-day calendar starting from the current week, with Sunday as the first day of each week
2. THE Week_View SHALL show time slots in 30-minute increments from 00:00 to 23:30
3. THE Week_View SHALL display scheduled tasks as blocks positioned at their scheduled times
4. THE Week_View SHALL show the task title, duration, and dependency status within each task block, where dependency status indicates whether the task has unmet prerequisites (displayed as "blocked") or has all prerequisites completed (displayed as "ready")
5. THE Week_View SHALL allow users to navigate to previous and next weeks, with a maximum navigation range of 52 weeks backward and 52 weeks forward from the current week
6. THE Week_View SHALL highlight the current day using a distinct background color applied to the entire day column and SHALL display a vertical line indicating the current time position
7. THE Week_View SHALL display time blocks as shaded regions indicating available periods, using a light background color different from both the task block background and the current day highlight color

### Requirement 5: Month View Visualization

**User Story:** As a user, I want to view my tasks in a monthly calendar format, so that I can plan ahead.

#### Acceptance Criteria

1. THE Month_View SHALL display a calendar grid with 7 columns representing days of the week and 5 to 6 rows representing weeks
2. THE Month_View SHALL display all days of the selected month, and shall also display days from the previous month and next month to complete the first and last weeks
3. THE Month_View SHALL display task count badges on each day that contains scheduled tasks, showing a numeric value up to 99 and "99+" for higher counts
4. THE Month_View SHALL display task titles within day cells, up to a maximum of 3 titles per cell, ordered by priority
5. THE Month_View SHALL allow users to navigate to previous and next months
6. THE Month_View SHALL allow users to click on a day to see a detailed task list in a modal or side panel, displaying task title, scheduled time, duration, and completion status for each task
7. THE Month_View SHALL highlight days that have scheduled tasks using a visual indicator (background color or border)

### Requirement 6: Task Completion and Rescheduling

**User Story:** As a user, I want to mark tasks as completed and have dependent tasks automatically rescheduled if needed, so that my schedule stays accurate.

#### Acceptance Criteria

1. WHEN a user marks a task as completed, THE System SHALL update the task status to completed
2. WHEN a user marks a task as completed AND the completion time is before the task's original scheduled end time, THE Scheduler SHALL attempt to reschedule pending dependent tasks to the earliest available time slots that start at or after the new completion time
3. WHEN a user marks a task as completed AND no earlier time slots exist for dependent tasks, THEN THE Scheduler SHALL maintain the original schedule for those tasks AND shall notify the user that no rescheduling was possible
4. WHEN a user marks a task as incomplete (reverting completion), THE System SHALL update the task status to pending AND shall set all dependent tasks with no other pending prerequisites to pending status
5. THE System SHALL display a notification message when tasks are automatically rescheduled, AND the notification SHALL remain visible for at least 5 seconds

### Requirement 7: Data Persistence

**User Story:** As a user, I want my tasks and schedules to persist across sessions, so that I can access them later.

#### Acceptance Criteria

1. WHEN a user creates or modifies a task, THE Data_Layer SHALL save the task to the database within 5 seconds
2. WHEN a user creates or modifies a time block, THE Data_Layer SHALL save the time block to the database within 5 seconds
3. WHEN the scheduler assigns a task to a time slot, THE Data_Layer SHALL save the scheduled task assignment to the database within 5 seconds
4. THE Data_Layer SHALL use database transactions to ensure data consistency, AND WHEN a transaction fails, THE Data_Layer SHALL rollback all changes AND notify the user of the failure
5. THE Data_Layer SHALL create indexes on user_id, scheduled_date, and task_status columns during database initialization

## Technical Implementation Notes

### Backend (Java)

- Use Spring Boot for REST API development
- Implement Controller-Service-Repository pattern
- Use Spring Data JPA for database operations
- Implement proper exception handling with @ControllerAdvice
- Use DTOs for API request/response objects

### Database (MySQL)

- Normalized schema design (3NF)
- Foreign key constraints for referential integrity
- Index on user_id for multi-user support
- Index on scheduled_date for calendar queries
- Index on task_status for filtering

### Frontend (Vue.js)

- Use Vue 3 with Composition API
- Implement component-based architecture
- Use Vue Router for navigation between views
- Use Axios for API calls
- Implement responsive design for week/month views

## Non-Functional Requirements

1. THE System SHALL support response times under 2 seconds for schedule generation
2. THE System SHALL handle up to 100 tasks per user without performance degradation
3. THE System SHALL display appropriate error messages for validation failures
4. THE System SHALL validate all user inputs on both frontend and backend