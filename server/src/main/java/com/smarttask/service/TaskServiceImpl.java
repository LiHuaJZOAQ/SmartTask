package com.smarttask.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smarttask.dto.*;
import com.smarttask.entity.*;
import com.smarttask.exception.ResourceNotFoundException;
import com.smarttask.exception.SelfDependencyException;
import com.smarttask.exception.CircularDependencyException;
import com.smarttask.mapper.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class TaskServiceImpl implements TaskService {
    
    private final TaskMapper taskMapper;
    private final SubTaskMapper subTaskMapper;
    private final SubTaskDependencyMapper dependencyMapper;

    public TaskServiceImpl(TaskMapper taskMapper, SubTaskMapper subTaskMapper, SubTaskDependencyMapper dependencyMapper) {
        this.taskMapper = taskMapper;
        this.subTaskMapper = subTaskMapper;
        this.dependencyMapper = dependencyMapper;
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public TaskDTO createTask(CreateTaskRequest request, Long userId) {
        // Validate sub-task duration sum
        int subTaskDurationSum = request.getSubTasks().stream()
                .mapToInt(SubTaskInput::getEstimatedDuration)
                .sum();
        int maxAllowed = (int) (request.getEstimatedDuration() * 1.1); // 10% tolerance
        
        if (subTaskDurationSum > maxAllowed) {
            throw new IllegalArgumentException("Sub-task duration sum (" + subTaskDurationSum + 
                    ") exceeds parent task duration (+10% tolerance): " + maxAllowed);
        }
        
        // Create task
        Task task = new Task();
        task.setUserId(userId);
        task.setTitle(request.getTitle());
        task.setDescription(request.getDescription());
        task.setEstimatedDuration(request.getEstimatedDuration());
        task.setPriority(request.getPriority());
        task.setStatus("pending");
        
        taskMapper.insert(task);
        
        // Map tempIds to actual sub-task IDs
        Map<String, Long> tempIdToId = new HashMap<>();
        
        // Create sub-tasks
        for (SubTaskInput input : request.getSubTasks()) {
            SubTask subTask = new SubTask();
            subTask.setParentTaskId(task.getId());
            subTask.setUserId(userId);
            subTask.setTitle(input.getTitle());
            subTask.setEstimatedDuration(input.getEstimatedDuration());
            subTask.setPriority(input.getPriority() != null ? input.getPriority() : task.getPriority());
            subTask.setStatus("pending");
            
            subTaskMapper.insert(subTask);
            tempIdToId.put(input.getTempId(), subTask.getId());
        }
        
        // Create dependencies
        if (request.getDependencies() != null) {
            for (SubTaskDependencyInput dep : request.getDependencies()) {
                Long subTaskId = tempIdToId.get(dep.getSubTaskTempId());
                Long prereqId = tempIdToId.get(dep.getPrereqSubTaskTempId());
                
                if (subTaskId == null || prereqId == null) {
                    continue;
                }
                
                // Check for self-dependency
                if (subTaskId.equals(prereqId)) {
                    throw new SelfDependencyException("A sub-task cannot depend on itself");
                }
                
                // Check for circular dependency
                validateNoCircularDependency(subTaskId, prereqId);
                
                SubTaskDependency dependency = new SubTaskDependency();
                dependency.setSubTaskId(subTaskId);
                dependency.setPrereqSubTaskId(prereqId);
                
                dependencyMapper.insert(dependency);
            }
        }
        
        return getTaskById(task.getId(), userId);
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public TaskDTO updateTask(Long id, UpdateTaskRequest request, Long userId) {
        Task task = taskMapper.selectOne(new LambdaQueryWrapper<Task>()
                .eq(Task::getId, id)
                .eq(Task::getUserId, userId));
        
        if (task == null) {
            throw new ResourceNotFoundException("Task not found");
        }
        
        if (request.getTitle() != null) {
            task.setTitle(request.getTitle());
        }
        if (request.getDescription() != null) {
            task.setDescription(request.getDescription());
        }
        if (request.getEstimatedDuration() != null) {
            task.setEstimatedDuration(request.getEstimatedDuration());
        }
        if (request.getPriority() != null) {
            task.setPriority(request.getPriority());
        }
        
        taskMapper.updateById(task);
        
        return getTaskById(id, userId);
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteTask(Long id, Long userId) {
        Task task = taskMapper.selectOne(new LambdaQueryWrapper<Task>()
                .eq(Task::getId, id)
                .eq(Task::getUserId, userId));
        
        if (task == null) {
            throw new ResourceNotFoundException("Task not found");
        }
        
        // Sub-tasks will be deleted via CASCADE
        taskMapper.deleteById(id);
    }
    
    @Override
    public List<TaskDTO> getAllTasks(Long userId) {
        List<Task> tasks = taskMapper.selectList(new LambdaQueryWrapper<Task>()
                .eq(Task::getUserId, userId)
                .orderByAsc(Task::getPriority)
                .orderByDesc(Task::getCreatedAt));
        
        return tasks.stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }
    
    @Override
    public TaskDTO getTaskById(Long id, Long userId) {
        Task task = taskMapper.selectOne(new LambdaQueryWrapper<Task>()
                .eq(Task::getId, id)
                .eq(Task::getUserId, userId));
        
        if (task == null) {
            throw new ResourceNotFoundException("Task not found");
        }
        
        return toDTO(task);
    }
    
    private TaskDTO toDTO(Task task) {
        List<SubTask> subTasks = subTaskMapper.selectList(new LambdaQueryWrapper<SubTask>()
                .eq(SubTask::getParentTaskId, task.getId()));
        
        List<SubTaskDTO> subTaskDTOs = subTasks.stream()
                .map(this::subTaskToDTO)
                .collect(Collectors.toList());
        
        // Check if all sub-tasks are completed
        if (!subTaskDTOs.isEmpty() && subTaskDTOs.stream().allMatch(s -> "completed".equals(s.getStatus()))) {
            if (!"completed".equals(task.getStatus())) {
                task.setStatus("completed");
                task.setCompletedAt(LocalDateTime.now());
                taskMapper.updateById(task);
            }
        }
        
        return new TaskDTO(
                task.getId(),
                task.getTitle(),
                task.getDescription(),
                task.getEstimatedDuration(),
                task.getPriority(),
                task.getStatus(),
                subTaskDTOs,
                task.getCreatedAt(),
                task.getUpdatedAt(),
                task.getCompletedAt()
        );
    }
    
    private SubTaskDTO subTaskToDTO(SubTask subTask) {
        // Get dependencies
        List<SubTaskDependency> prereqs = dependencyMapper.selectList(
                new LambdaQueryWrapper<SubTaskDependency>()
                        .eq(SubTaskDependency::getSubTaskId, subTask.getId()));
        
        List<Long> prereqIds = prereqs.stream()
                .map(SubTaskDependency::getPrereqSubTaskId)
                .collect(Collectors.toList());
        
        List<Long> dependentIds = dependencyMapper.selectList(
                new LambdaQueryWrapper<SubTaskDependency>()
                        .eq(SubTaskDependency::getPrereqSubTaskId, subTask.getId()))
                .stream()
                .map(SubTaskDependency::getSubTaskId)
                .collect(Collectors.toList());
        
        // Check if sub-task has unmet prerequisites
        boolean hasUnmetPrerequisites = !prereqIds.isEmpty() && prereqIds.stream()
                .anyMatch(prereqId -> {
                    SubTask prereq = subTaskMapper.selectById(prereqId);
                    return prereq == null || !"completed".equals(prereq.getStatus());
                });
        
        return new SubTaskDTO(
                subTask.getId(),
                subTask.getParentTaskId(),
                subTask.getTitle(),
                subTask.getEstimatedDuration(),
                subTask.getPriority(),
                subTask.getStatus(),
                prereqIds,
                dependentIds,
                null,
                subTask.getCompletedAt()
        );
    }
    
    private void validateNoCircularDependency(Long subTaskId, Long prereqId) {
        // DFS to detect cycles
        Set<Long> visited = new HashSet<>();
        Set<Long> recursionStack = new HashSet<>();
        
        if (hasCycle(subTaskId, prereqId, visited, recursionStack)) {
            throw new CircularDependencyException("Adding this dependency would create a circular dependency");
        }
    }
    
    private boolean hasCycle(Long current, Long target, Set<Long> visited, Set<Long> recursionStack) {
        if (recursionStack.contains(current)) {
            return true;
        }
        if (visited.contains(current)) {
            return false;
        }
        
        visited.add(current);
        recursionStack.add(current);
        
        // If we're trying to add an edge to target, check if target can reach current
        if (current.equals(target)) {
            // Check if target can reach current through existing dependencies
            List<SubTaskDependency> deps = dependencyMapper.selectList(
                    new LambdaQueryWrapper<SubTaskDependency>()
                            .eq(SubTaskDependency::getPrereqSubTaskId, target));
            
            for (SubTaskDependency dep : deps) {
                if (hasCycle(dep.getSubTaskId(), current, visited, recursionStack)) {
                    return true;
                }
            }
        }
        
        // Check all dependencies where current is the prerequisite
        List<SubTaskDependency> deps = dependencyMapper.selectList(
                new LambdaQueryWrapper<SubTaskDependency>()
                        .eq(SubTaskDependency::getPrereqSubTaskId, current));
        
        for (SubTaskDependency dep : deps) {
            if (hasCycle(dep.getSubTaskId(), target, visited, recursionStack)) {
                return true;
            }
        }
        
        recursionStack.remove(current);
        return false;
    }
}