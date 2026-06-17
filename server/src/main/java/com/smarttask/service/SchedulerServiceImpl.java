package com.smarttask.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smarttask.dto.*;
import com.smarttask.entity.*;
import com.smarttask.mapper.*;
import com.smarttask.scheduler.TimeSlot;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class SchedulerServiceImpl implements SchedulerService {
    
    private final TaskMapper taskMapper;
    private final SubTaskMapper subTaskMapper;
    private final SubTaskDependencyMapper dependencyMapper;
    private final TimeBlockMapper timeBlockMapper;
    private final ScheduledSubTaskMapper scheduledSubTaskMapper;

    public SchedulerServiceImpl(TaskMapper taskMapper, SubTaskMapper subTaskMapper,
                                SubTaskDependencyMapper dependencyMapper, TimeBlockMapper timeBlockMapper,
                                ScheduledSubTaskMapper scheduledSubTaskMapper) {
        this.taskMapper = taskMapper;
        this.subTaskMapper = subTaskMapper;
        this.dependencyMapper = dependencyMapper;
        this.timeBlockMapper = timeBlockMapper;
        this.scheduledSubTaskMapper = scheduledSubTaskMapper;
    }
    
    private static final int SCHEDULE_WINDOW_DAYS = 84;
    private static final int MIN_SLOT_DURATION = 15;
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ScheduleResultDTO generateSchedule(Long userId) {
        // 1. Load pending sub-tasks
        List<SubTask> pendingSubTasks = subTaskMapper.selectList(new LambdaQueryWrapper<SubTask>()
                .eq(SubTask::getUserId, userId)
                .in(SubTask::getStatus, List.of("pending", "in-progress")));
        
        // 2. Load time blocks
        List<TimeBlock> timeBlocks = timeBlockMapper.selectList(new LambdaQueryWrapper<TimeBlock>()
                .eq(TimeBlock::getUserId, userId));
        
        // 3. Expand time blocks to slots
        LocalDate today = LocalDate.now();
        LocalDate scheduleTo = today.plusDays(SCHEDULE_WINDOW_DAYS);
        List<TimeSlot> slots = expandTimeBlocks(toDTOList(timeBlocks), today, scheduleTo);
        
        // 4. Build dependency graph and find ready sub-tasks
        Map<Long, List<Long>> graph = buildGraph(pendingSubTasks);
        Map<Long, SubTask> subTaskMap = pendingSubTasks.stream()
                .collect(Collectors.toMap(SubTask::getId, s -> s));
        
        // 5. Kahn topological sort
        List<Long> orderedIds = topologicalSort(graph, subTaskMap);
        
        // 6. Initialize ready queue sorted by priority then id
        Queue<Long> readyQueue = new PriorityQueue<>(Comparator
                .comparingInt((Long id) -> subTaskMap.get(id).getPriority())
                .thenComparingLong(Long::valueOf));
        
        // Add initially ready sub-tasks (no prerequisites)
        for (Long id : orderedIds) {
            if (graph.getOrDefault(id, Collections.emptyList()).isEmpty()) {
                readyQueue.add(id);
            }
        }
        
        // 7. Greedy assignment
        Map<Long, List<ScheduledSubTask>> assignments = new LinkedHashMap<>();
        List<String> unschedulable = new ArrayList<>();
        
        for (TimeSlot slot : slots) {
            if (readyQueue.isEmpty()) break;
            
            List<Long> skipped = new ArrayList<>();
            Long selectedId = null;
            
            while (!readyQueue.isEmpty()) {
                Long candidateId = readyQueue.poll();
                SubTask candidate = subTaskMap.get(candidateId);
                
                if (canFit(candidate, slot)) {
                    selectedId = candidateId;
                    break;
                } else {
                    skipped.add(candidateId);
                }
            }
            
            // Re-add skipped items
            readyQueue.addAll(skipped);
            
            if (selectedId == null) continue;
            
            SubTask subTask = subTaskMap.get(selectedId);
            int remainingDuration = getRemainingDuration(subTask, assignments.get(selectedId));
            
            if (remainingDuration <= 0) {
                // Already fully scheduled, move dependents to ready
                addDependentsToReady(selectedId, orderedIds, subTaskMap, readyQueue);
                continue;
            }
            
            // Assign to slot
            int assignDuration = Math.min(remainingDuration, slot.getDurationMinutes());
            LocalTime startTime = slot.getStartTime();
            LocalTime endTime = startTime.plusMinutes(assignDuration);
            
            ScheduledSubTask scheduled = new ScheduledSubTask();
            scheduled.setSubTaskId(selectedId);
            scheduled.setUserId(userId);
            scheduled.setScheduledDate(slot.getDate());
            scheduled.setStartTime(startTime);
            scheduled.setEndTime(endTime);
            scheduled.setDuration(assignDuration);
            
            scheduledSubTaskMapper.insert(scheduled);
            
            assignments.computeIfAbsent(selectedId, k -> new ArrayList<>()).add(scheduled);
            
            // Check if fully scheduled
            int newRemaining = getRemainingDuration(subTask, assignments.get(selectedId));
            if (newRemaining <= 0) {
                addDependentsToReady(selectedId, orderedIds, subTaskMap, readyQueue);
            }
        }
        
        // 8. Collect unschedulable (fully or partially unscheduled)
        for (SubTask subTask : pendingSubTasks) {
            List<ScheduledSubTask> assigned = assignments.get(subTask.getId());
            if (assigned == null || getRemainingDuration(subTask, assigned) > 0) {
                unschedulable.add(subTask.getTitle());
            }
        }
        
        // 9. Convert to DTOs
        List<ScheduledSubTaskDTO> result = assignments.values().stream()
                .flatMap(List::stream)
                .map(this::toScheduledDTO)
                .collect(Collectors.toList());
        
        return new ScheduleResultDTO(result, unschedulable, false, null);
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ScheduleResultDTO rescheduleAfterCompletion(Long subTaskId, LocalDateTime completionTime, Long userId) {
        // Get the completed sub-task
        SubTask completedSubTask = subTaskMapper.selectOne(new LambdaQueryWrapper<SubTask>()
                .eq(SubTask::getId, subTaskId)
                .eq(SubTask::getUserId, userId));
        
        if (completedSubTask == null) {
            return new ScheduleResultDTO(List.of(), List.of(), false, null);
        }
        
        // Check if completed before scheduled end
        List<ScheduledSubTask> scheduledList = scheduledSubTaskMapper.selectList(
                new LambdaQueryWrapper<ScheduledSubTask>()
                        .eq(ScheduledSubTask::getSubTaskId, subTaskId)
                        .orderByAsc(ScheduledSubTask::getScheduledDate)
                        .orderByAsc(ScheduledSubTask::getStartTime));
        
        if (scheduledList.isEmpty()) {
            return new ScheduleResultDTO(List.of(), List.of(), false, null);
        }
        
        ScheduledSubTask lastScheduled = scheduledList.get(scheduledList.size() - 1);
        LocalDateTime scheduledEnd = LocalDateTime.of(lastScheduled.getScheduledDate(), lastScheduled.getEndTime());
        
        boolean rescheduled = false;
        String notification = null;
        
        if (completionTime.isBefore(scheduledEnd)) {
            // Try to reschedule dependents earlier
            LocalDate completionDate = completionTime.toLocalDate();
            LocalTime completionTimeOfDay = completionTime.toLocalTime();
            
            // Get dependent sub-tasks
            List<SubTaskDependency> dependentDeps = dependencyMapper.selectList(
                    new LambdaQueryWrapper<SubTaskDependency>()
                            .eq(SubTaskDependency::getPrereqSubTaskId, subTaskId));
            
            List<Long> dependentIds = dependentDeps.stream()
                    .map(SubTaskDependency::getSubTaskId)
                    .collect(Collectors.toList());
            
            if (!dependentIds.isEmpty()) {
                // Get time blocks from completion date
                List<TimeBlock> timeBlocks = timeBlockMapper.selectList(new LambdaQueryWrapper<TimeBlock>()
                        .eq(TimeBlock::getUserId, userId));
                
                List<TimeSlot> slots = expandTimeBlocks(toDTOList(timeBlocks), 
                        completionDate, completionDate.plusDays(SCHEDULE_WINDOW_DAYS));
                
                // Filter slots to only those after completion time
                slots = slots.stream()
                        .filter(s -> s.getDate().isAfter(completionDate) || 
                                (s.getDate().isEqual(completionDate) && !s.getStartTime().isBefore(completionTimeOfDay)))
                        .collect(Collectors.toList());
                
                // Reschedule dependents
                for (Long depId : dependentIds) {
                    SubTask dep = subTaskMapper.selectById(depId);
                    if (dep == null || !"pending".equals(dep.getStatus())) continue;
                    
                    // Check if all prerequisites are now completed
                    List<SubTaskDependency> prereqs = dependencyMapper.selectList(
                            new LambdaQueryWrapper<SubTaskDependency>()
                                    .eq(SubTaskDependency::getSubTaskId, depId));
                    
                    boolean allCompleted = prereqs.stream().allMatch(p -> {
                        SubTask prereq = subTaskMapper.selectById(p.getPrereqSubTaskId());
                        return prereq != null && "completed".equals(prereq.getStatus());
                    });
                    
                    if (!allCompleted) continue;
                    
                    // Try to schedule earlier
                    for (TimeSlot slot : slots) {
                        if (canFit(dep, slot)) {
                            int assignDuration = Math.min(dep.getEstimatedDuration(), slot.getDurationMinutes());
                            
                            ScheduledSubTask scheduled = new ScheduledSubTask();
                            scheduled.setSubTaskId(depId);
                            scheduled.setUserId(userId);
                            scheduled.setScheduledDate(slot.getDate());
                            scheduled.setStartTime(slot.getStartTime());
                            scheduled.setEndTime(slot.getStartTime().plusMinutes(assignDuration));
                            scheduled.setDuration(assignDuration);
                            
                            scheduledSubTaskMapper.insert(scheduled);
                            rescheduled = true;
                            break;
                        }
                    }
                }
            }
            
            if (rescheduled) {
                notification = "Some dependent sub-tasks have been rescheduled to earlier times";
            }
        }
        
        List<ScheduledSubTaskDTO> scheduled = getScheduledInRange(LocalDate.now(), 
                LocalDate.now().plusDays(SCHEDULE_WINDOW_DAYS), userId);
        
        return new ScheduleResultDTO(scheduled, List.of(), rescheduled, notification);
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ScheduleResultDTO rescheduleAfterTimeBlockChange(Long userId) {
        // Delete existing scheduled sub-tasks that are pending
        List<SubTask> pendingSubTasks = subTaskMapper.selectList(new LambdaQueryWrapper<SubTask>()
                .eq(SubTask::getUserId, userId)
                .eq(SubTask::getStatus, "pending"));
        
        List<Long> pendingIds = pendingSubTasks.stream()
                .map(SubTask::getId)
                .collect(Collectors.toList());
        
        if (!pendingIds.isEmpty()) {
            scheduledSubTaskMapper.delete(new LambdaQueryWrapper<ScheduledSubTask>()
                    .eq(ScheduledSubTask::getUserId, userId)
                    .in(ScheduledSubTask::getSubTaskId, pendingIds));
        }
        
        // Regenerate schedule
        return generateSchedule(userId);
    }
    
    @Override
    public List<ScheduledSubTaskDTO> getScheduledInRange(LocalDate start, LocalDate end, Long userId) {
        List<ScheduledSubTask> scheduled = scheduledSubTaskMapper.selectList(
                new LambdaQueryWrapper<ScheduledSubTask>()
                        .eq(ScheduledSubTask::getUserId, userId)
                        .ge(ScheduledSubTask::getScheduledDate, start)
                        .le(ScheduledSubTask::getScheduledDate, end)
                        .orderByAsc(ScheduledSubTask::getScheduledDate)
                        .orderByAsc(ScheduledSubTask::getStartTime));
        
        Map<Long, Task> taskMap = taskMapper.selectList(new LambdaQueryWrapper<Task>()
                .eq(Task::getUserId, userId))
                .stream()
                .collect(Collectors.toMap(Task::getId, t -> t));
        
        Map<Long, SubTask> subTaskMap = subTaskMapper.selectList(new LambdaQueryWrapper<SubTask>()
                .eq(SubTask::getUserId, userId))
                .stream()
                .collect(Collectors.toMap(SubTask::getId, s -> s));
        
        return scheduled.stream()
                .map(s -> {
                    SubTask subTask = subTaskMap.get(s.getSubTaskId());
                    Task parentTask = subTask != null ? taskMap.get(subTask.getParentTaskId()) : null;
                    
                    // Check for unmet prerequisites
                    List<SubTaskDependency> prereqs = dependencyMapper.selectList(
                            new LambdaQueryWrapper<SubTaskDependency>()
                                    .eq(SubTaskDependency::getSubTaskId, s.getSubTaskId()));
                    
                    boolean hasUnmet = prereqs.stream()
                            .anyMatch(p -> {
                                SubTask prereq = subTaskMapper.selectById(p.getPrereqSubTaskId());
                                return prereq == null || !"completed".equals(prereq.getStatus());
                            });
                    
                    return new ScheduledSubTaskDTO(
                            s.getId(),
                            s.getSubTaskId(),
                            subTask != null ? subTask.getTitle() : null,
                            subTask != null ? subTask.getParentTaskId() : null,
                            parentTask != null ? parentTask.getTitle() : null,
                            s.getScheduledDate(),
                            s.getStartTime(),
                            s.getEndTime(),
                            s.getDuration(),
                            subTask != null ? subTask.getPriority() : null,
                            subTask != null ? subTask.getStatus() : null,
                            hasUnmet
                    );
                })
                .collect(Collectors.toList());
    }
    
    @Override
    public List<String> getUnschedulableSubTaskNames(Long userId) {
        List<SubTask> allSubTasks = subTaskMapper.selectList(new LambdaQueryWrapper<SubTask>()
                .eq(SubTask::getUserId, userId)
                .in(SubTask::getStatus, List.of("pending", "in-progress")));
        
        Set<Long> scheduledSubTaskIds = scheduledSubTaskMapper.selectList(
                new LambdaQueryWrapper<ScheduledSubTask>()
                        .eq(ScheduledSubTask::getUserId, userId))
                .stream()
                .map(ScheduledSubTask::getSubTaskId)
                .collect(Collectors.toSet());
        
        return allSubTasks.stream()
                .filter(s -> !scheduledSubTaskIds.contains(s.getId()))
                .map(SubTask::getTitle)
                .collect(Collectors.toList());
    }
    
    @Override
    public List<TimeSlot> expandTimeBlocks(List<TimeBlockDTO> blocks, LocalDate from, LocalDate to) {
        List<TimeSlot> slots = new ArrayList<>();
        
        for (TimeBlockDTO block : blocks) {
            if ("recurring".equals(block.getType())) {
                // Expand recurring blocks
                LocalDate current = from;
                while (!current.isAfter(to)) {
                    if (current.getDayOfWeek().getValue() == block.getDayOfWeek()) {
                        slots.add(new TimeSlot(current, block.getStartTime(), block.getEndTime()));
                    }
                    current = current.plusDays(1);
                }
            } else {
                // One-time block
                if (!block.getDate().isBefore(from) && !block.getDate().isAfter(to)) {
                    slots.add(new TimeSlot(block.getDate(), block.getStartTime(), block.getEndTime()));
                }
            }
        }
        
        // Sort slots chronologically
        slots.sort(Comparator.comparing(TimeSlot::getDate)
                .thenComparing(TimeSlot::getStartTime));
        
        return slots;
    }
    
    private List<TimeBlockDTO> toDTOList(List<TimeBlock> blocks) {
        return blocks.stream().map(b -> {
            int duration = (int) java.time.Duration.between(b.getStartTime(), b.getEndTime()).toMinutes();
            return new TimeBlockDTO(b.getId(), b.getType(), b.getDayOfWeek(), b.getDate(), 
                    b.getStartTime(), b.getEndTime(), duration);
        }).collect(Collectors.toList());
    }
    
    Map<Long, List<Long>> buildGraph(List<SubTask> subTasks) {
        Map<Long, List<Long>> graph = new HashMap<>();
        
        for (SubTask subTask : subTasks) {
            List<SubTaskDependency> deps = dependencyMapper.selectList(
                    new LambdaQueryWrapper<SubTaskDependency>()
                            .eq(SubTaskDependency::getSubTaskId, subTask.getId()));
            
            List<Long> prereqIds = deps.stream()
                    .map(SubTaskDependency::getPrereqSubTaskId)
                    .collect(Collectors.toList());
            
            // Only include edges to sub-tasks in our list
            Set<Long> subTaskIds = subTasks.stream().map(SubTask::getId).collect(Collectors.toSet());
            prereqIds = prereqIds.stream()
                    .filter(subTaskIds::contains)
                    .collect(Collectors.toList());
            
            graph.put(subTask.getId(), prereqIds);
        }
        
        return graph;
    }
    
    private List<Long> topologicalSort(Map<Long, List<Long>> graph, Map<Long, SubTask> subTaskMap) {
        Map<Long, Integer> inDegree = new HashMap<>();
        
        // Calculate in-degrees
        for (Long id : graph.keySet()) {
            inDegree.putIfAbsent(id, 0);
            for (Long prereq : graph.get(id)) {
                inDegree.merge(prereq, 0, Integer::sum);
                inDegree.computeIfPresent(prereq, (k, v) -> v + 1);
            }
        }
        
        // Topological sort using Kahn's algorithm
        Queue<Long> queue = new LinkedList<>();
        List<Long> result = new ArrayList<>();
        
        for (Long id : graph.keySet()) {
            if (inDegree.getOrDefault(id, 0) == 0) {
                queue.add(id);
            }
        }
        
        while (!queue.isEmpty()) {
            Long current = queue.poll();
            result.add(current);
            
            for (Long id : graph.keySet()) {
                List<Long> prereqs = graph.get(id);
                if (prereqs != null && prereqs.contains(current)) {
                    int newDegree = inDegree.get(id) - 1;
                    inDegree.put(id, newDegree);
                    if (newDegree == 0) {
                        queue.add(id);
                    }
                }
            }
        }
        
        return result;
    }
    
    private boolean canFit(SubTask subTask, TimeSlot slot) {
        int remainingDuration = subTask.getEstimatedDuration();
        
        // Get already scheduled duration
        List<ScheduledSubTask> existing = scheduledSubTaskMapper.selectList(
                new LambdaQueryWrapper<ScheduledSubTask>()
                        .eq(ScheduledSubTask::getSubTaskId, subTask.getId()));
        
        remainingDuration -= existing.stream().mapToInt(ScheduledSubTask::getDuration).sum();
        
        return remainingDuration > 0 && slot.getDurationMinutes() >= MIN_SLOT_DURATION;
    }
    
    private int getRemainingDuration(SubTask subTask, List<ScheduledSubTask> scheduled) {
        int total = subTask.getEstimatedDuration();
        if (scheduled != null) {
            total -= scheduled.stream().mapToInt(ScheduledSubTask::getDuration).sum();
        }
        return Math.max(0, total);
    }
    
    private void addDependentsToReady(Long completedId, List<Long> orderedIds, 
            Map<Long, SubTask> subTaskMap, Queue<Long> readyQueue) {
        
        // Find all sub-tasks that depend on completedId
        for (Long id : orderedIds) {
            List<Long> prereqs = subTaskMapper.selectList(new LambdaQueryWrapper<SubTask>())
                    .stream()
                    .filter(s -> s.getId().equals(id))
                    .flatMap(s -> dependencyMapper.selectList(
                            new LambdaQueryWrapper<SubTaskDependency>()
                                    .eq(SubTaskDependency::getSubTaskId, s.getId()))
                            .stream()
                            .map(SubTaskDependency::getPrereqSubTaskId))
                    .collect(Collectors.toList());
            
            if (prereqs.contains(completedId)) {
                // Check if all prerequisites are now completed
                List<SubTaskDependency> allPrereqs = dependencyMapper.selectList(
                        new LambdaQueryWrapper<SubTaskDependency>()
                                .eq(SubTaskDependency::getSubTaskId, id));
                
                boolean allCompleted = allPrereqs.stream()
                        .allMatch(p -> {
                            SubTask prereq = subTaskMapper.selectById(p.getPrereqSubTaskId());
                            return prereq != null && "completed".equals(prereq.getStatus());
                        });
                
                if (allCompleted) {
                    readyQueue.add(id);
                }
            }
        }
    }
    
    private ScheduledSubTaskDTO toScheduledDTO(ScheduledSubTask scheduled) {
        SubTask subTask = subTaskMapper.selectById(scheduled.getSubTaskId());
        Task parentTask = subTask != null ? taskMapper.selectById(subTask.getParentTaskId()) : null;
        
        // Check unmet prerequisites
        List<SubTaskDependency> prereqs = dependencyMapper.selectList(
                new LambdaQueryWrapper<SubTaskDependency>()
                        .eq(SubTaskDependency::getSubTaskId, scheduled.getSubTaskId()));
        
        boolean hasUnmet = prereqs.stream()
                .anyMatch(p -> {
                    SubTask prereq = subTaskMapper.selectById(p.getPrereqSubTaskId());
                    return prereq == null || !"completed".equals(prereq.getStatus());
                });
        
        return new ScheduledSubTaskDTO(
                scheduled.getId(),
                scheduled.getSubTaskId(),
                subTask != null ? subTask.getTitle() : null,
                subTask != null ? subTask.getParentTaskId() : null,
                parentTask != null ? parentTask.getTitle() : null,
                scheduled.getScheduledDate(),
                scheduled.getStartTime(),
                scheduled.getEndTime(),
                scheduled.getDuration(),
                subTask != null ? subTask.getPriority() : null,
                subTask != null ? subTask.getStatus() : null,
                hasUnmet
        );
    }
}