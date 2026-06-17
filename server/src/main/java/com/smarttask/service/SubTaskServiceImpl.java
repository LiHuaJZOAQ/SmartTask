package com.smarttask.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smarttask.dto.SubTaskDTO;
import com.smarttask.dto.ScheduledSubTaskDTO;
import com.smarttask.entity.*;
import com.smarttask.exception.CircularDependencyException;
import com.smarttask.exception.ResourceNotFoundException;
import com.smarttask.exception.SelfDependencyException;
import com.smarttask.mapper.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class SubTaskServiceImpl implements SubTaskService {
    
    private final SubTaskMapper subTaskMapper;
    private final TaskMapper taskMapper;
    private final SubTaskDependencyMapper dependencyMapper;
    private final ScheduledSubTaskMapper scheduledSubTaskMapper;

    public SubTaskServiceImpl(SubTaskMapper subTaskMapper, TaskMapper taskMapper,
                              SubTaskDependencyMapper dependencyMapper, ScheduledSubTaskMapper scheduledSubTaskMapper) {
        this.subTaskMapper = subTaskMapper;
        this.taskMapper = taskMapper;
        this.dependencyMapper = dependencyMapper;
        this.scheduledSubTaskMapper = scheduledSubTaskMapper;
    }
    
    @Override
    public SubTaskDTO getById(Long id, Long userId) {
        SubTask subTask = subTaskMapper.selectOne(new LambdaQueryWrapper<SubTask>()
                .eq(SubTask::getId, id)
                .eq(SubTask::getUserId, userId));
        
        if (subTask == null) {
            throw new ResourceNotFoundException("Sub-task not found");
        }
        
        return subTaskToDTO(subTask);
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public SubTaskDTO markCompleted(Long id, LocalDateTime completionTime, Long userId) {
        SubTask subTask = subTaskMapper.selectOne(new LambdaQueryWrapper<SubTask>()
                .eq(SubTask::getId, id)
                .eq(SubTask::getUserId, userId));
        
        if (subTask == null) {
            throw new ResourceNotFoundException("Sub-task not found");
        }
        
        subTask.setStatus("completed");
        subTask.setCompletedAt(completionTime != null ? completionTime : LocalDateTime.now());
        subTaskMapper.updateById(subTask);
        
        // Propagate to dependent sub-tasks
        propagateToDependents(id);
        
        // Update parent task status
        updateParentTaskStatus(subTask.getParentTaskId());
        
        return subTaskToDTO(subTask);
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public SubTaskDTO markIncomplete(Long id, Long userId) {
        SubTask subTask = subTaskMapper.selectOne(new LambdaQueryWrapper<SubTask>()
                .eq(SubTask::getId, id)
                .eq(SubTask::getUserId, userId));
        
        if (subTask == null) {
            throw new ResourceNotFoundException("Sub-task not found");
        }
        
        subTask.setStatus("pending");
        subTask.setCompletedAt(null);
        subTaskMapper.updateById(subTask);
        
        // Revert dependent sub-tasks with no other pending prerequisites
        revertDependents(id);
        
        // Update parent task status
        updateParentTaskStatus(subTask.getParentTaskId());
        
        return subTaskToDTO(subTask);
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addDependency(Long subTaskId, Long prereqId, Long userId) {
        // Verify ownership
        SubTask subTask = subTaskMapper.selectOne(new LambdaQueryWrapper<SubTask>()
                .eq(SubTask::getId, subTaskId)
                .eq(SubTask::getUserId, userId));
        
        SubTask prereq = subTaskMapper.selectOne(new LambdaQueryWrapper<SubTask>()
                .eq(SubTask::getId, prereqId)
                .eq(SubTask::getUserId, userId));
        
        if (subTask == null || prereq == null) {
            throw new ResourceNotFoundException("Sub-task not found");
        }
        
        // Check for self-dependency
        if (subTaskId.equals(prereqId)) {
            throw new SelfDependencyException("A sub-task cannot depend on itself");
        }
        
        // Check for circular dependency
        validateNoCircularDependency(subTaskId, prereqId);
        
        // Check if dependency already exists
        long exists = dependencyMapper.selectCount(new LambdaQueryWrapper<SubTaskDependency>()
                .eq(SubTaskDependency::getSubTaskId, subTaskId)
                .eq(SubTaskDependency::getPrereqSubTaskId, prereqId));
        
        if (exists > 0) {
            return; // Already exists
        }
        
        SubTaskDependency dependency = new SubTaskDependency();
        dependency.setSubTaskId(subTaskId);
        dependency.setPrereqSubTaskId(prereqId);
        
        dependencyMapper.insert(dependency);
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeDependency(Long subTaskId, Long prereqId, Long userId) {
        // Verify ownership
        SubTask subTask = subTaskMapper.selectOne(new LambdaQueryWrapper<SubTask>()
                .eq(SubTask::getId, subTaskId)
                .eq(SubTask::getUserId, userId));
        
        if (subTask == null) {
            throw new ResourceNotFoundException("Sub-task not found");
        }
        
        dependencyMapper.delete(new LambdaQueryWrapper<SubTaskDependency>()
                .eq(SubTaskDependency::getSubTaskId, subTaskId)
                .eq(SubTaskDependency::getPrereqSubTaskId, prereqId));
    }
    
    private void propagateToDependents(Long completedSubTaskId) {
        // Find all sub-tasks that depend on this one
        List<SubTaskDependency> dependentDeps = dependencyMapper.selectList(
                new LambdaQueryWrapper<SubTaskDependency>()
                        .eq(SubTaskDependency::getPrereqSubTaskId, completedSubTaskId));
        
        for (SubTaskDependency dep : dependentDeps) {
            SubTask dependent = subTaskMapper.selectById(dep.getSubTaskId());
            if (dependent == null) continue;
            
            // Check if all prerequisites are completed
            List<SubTaskDependency> prereqs = dependencyMapper.selectList(
                    new LambdaQueryWrapper<SubTaskDependency>()
                            .eq(SubTaskDependency::getSubTaskId, dependent.getId()));
            
            boolean allCompleted = prereqs.stream()
                    .allMatch(p -> {
                        SubTask prereq = subTaskMapper.selectById(p.getPrereqSubTaskId());
                        return prereq != null && "completed".equals(prereq.getStatus());
                    });
            
            if (allCompleted && "pending".equals(dependent.getStatus())) {
                dependent.setStatus("in-progress");
                subTaskMapper.updateById(dependent);
            }
        }
    }
    
    private void revertDependents(Long revertedSubTaskId) {
        // Find all sub-tasks that depend on this one
        List<SubTaskDependency> dependentDeps = dependencyMapper.selectList(
                new LambdaQueryWrapper<SubTaskDependency>()
                        .eq(SubTaskDependency::getPrereqSubTaskId, revertedSubTaskId));
        
        for (SubTaskDependency dep : dependentDeps) {
            SubTask dependent = subTaskMapper.selectById(dep.getSubTaskId());
            if (dependent == null || !"completed".equals(dependent.getStatus())) continue;
            
            // Check if there are other pending prerequisites
            List<SubTaskDependency> prereqs = dependencyMapper.selectList(
                    new LambdaQueryWrapper<SubTaskDependency>()
                            .eq(SubTaskDependency::getSubTaskId, dependent.getId()));
            
            boolean hasOtherPendingPrereqs = prereqs.stream()
                    .anyMatch(p -> {
                        SubTask prereq = subTaskMapper.selectById(p.getPrereqSubTaskId());
                        return prereq != null && !"completed".equals(prereq.getStatus());
                    });
            
            if (hasOtherPendingPrereqs) {
                dependent.setStatus("in-progress");
                subTaskMapper.updateById(dependent);
            } else {
                dependent.setStatus("pending");
                dependent.setCompletedAt(null);
                subTaskMapper.updateById(dependent);
            }
        }
    }
    
    private void updateParentTaskStatus(Long parentTaskId) {
        List<SubTask> subTasks = subTaskMapper.selectList(
                new LambdaQueryWrapper<SubTask>()
                        .eq(SubTask::getParentTaskId, parentTaskId));
        
        Task parentTask = taskMapper.selectById(parentTaskId);
        if (parentTask == null) return;
        
        boolean allCompleted = subTasks.stream()
                .allMatch(s -> "completed".equals(s.getStatus()));
        boolean anyInProgress = subTasks.stream()
                .anyMatch(s -> "in-progress".equals(s.getStatus()));
        
        if (allCompleted && !"completed".equals(parentTask.getStatus())) {
            parentTask.setStatus("completed");
            parentTask.setCompletedAt(LocalDateTime.now());
            taskMapper.updateById(parentTask);
        } else if (anyInProgress && "pending".equals(parentTask.getStatus())) {
            parentTask.setStatus("in-progress");
            taskMapper.updateById(parentTask);
        } else if (!anyInProgress && !allCompleted && "in-progress".equals(parentTask.getStatus())) {
            parentTask.setStatus("pending");
            taskMapper.updateById(parentTask);
        }
    }
    
    private SubTaskDTO subTaskToDTO(SubTask subTask) {
        // Get prerequisites
        List<SubTaskDependency> prereqs = dependencyMapper.selectList(
                new LambdaQueryWrapper<SubTaskDependency>()
                        .eq(SubTaskDependency::getSubTaskId, subTask.getId()));
        
        List<Long> prereqIds = prereqs.stream()
                .map(SubTaskDependency::getPrereqSubTaskId)
                .collect(Collectors.toList());
        
        // Get dependents
        List<SubTaskDependency> dependents = dependencyMapper.selectList(
                new LambdaQueryWrapper<SubTaskDependency>()
                        .eq(SubTaskDependency::getPrereqSubTaskId, subTask.getId()));
        
        List<Long> dependentIds = dependents.stream()
                .map(SubTaskDependency::getSubTaskId)
                .collect(Collectors.toList());
        
        // Get scheduled info
        List<ScheduledSubTask> scheduled = scheduledSubTaskMapper.selectList(
                new LambdaQueryWrapper<ScheduledSubTask>()
                        .eq(ScheduledSubTask::getSubTaskId, subTask.getId()));
        
        ScheduledSubTaskDTO scheduledDTO = null;
        if (!scheduled.isEmpty()) {
            ScheduledSubTask first = scheduled.get(0);
            scheduledDTO = new ScheduledSubTaskDTO(
                    first.getId(),
                    subTask.getId(),
                    subTask.getTitle(),
                    subTask.getParentTaskId(),
                    null,
                    first.getScheduledDate(),
                    first.getStartTime(),
                    first.getEndTime(),
                    first.getDuration(),
                    subTask.getPriority(),
                    subTask.getStatus(),
                    !prereqIds.isEmpty() && prereqIds.stream()
                            .anyMatch(pid -> {
                                SubTask prereq = subTaskMapper.selectById(pid);
                                return prereq == null || !"completed".equals(prereq.getStatus());
                            })
            );
        }
        
        return new SubTaskDTO(
                subTask.getId(),
                subTask.getParentTaskId(),
                subTask.getTitle(),
                subTask.getEstimatedDuration(),
                subTask.getPriority(),
                subTask.getStatus(),
                prereqIds,
                dependentIds,
                scheduledDTO,
                subTask.getCompletedAt()
        );
    }
    
    private void validateNoCircularDependency(Long subTaskId, Long prereqId) {
        // Build adjacency list from existing dependencies
        Map<Long, List<Long>> graph = new HashMap<>();
        
        List<SubTaskDependency> allDeps = dependencyMapper.selectList(null);
        for (SubTaskDependency dep : allDeps) {
            graph.computeIfAbsent(dep.getPrereqSubTaskId(), k -> new ArrayList<>())
                    .add(dep.getSubTaskId());
        }
        
        // Add the new edge
        graph.computeIfAbsent(prereqId, k -> new ArrayList<>()).add(subTaskId);
        
        // DFS to detect cycle
        Set<Long> visited = new HashSet<>();
        Set<Long> recursionStack = new HashSet<>();
        
        if (hasCycle(subTaskId, graph, visited, recursionStack)) {
            throw new CircularDependencyException("Adding this dependency would create a circular dependency");
        }
    }
    
    private boolean hasCycle(Long node, Map<Long, List<Long>> graph, Set<Long> visited, Set<Long> recursionStack) {
        if (recursionStack.contains(node)) {
            return true;
        }
        if (visited.contains(node)) {
            return false;
        }
        
        visited.add(node);
        recursionStack.add(node);
        
        List<Long> neighbors = graph.getOrDefault(node, Collections.emptyList());
        for (Long neighbor : neighbors) {
            if (hasCycle(neighbor, graph, visited, recursionStack)) {
                return true;
            }
        }
        
        recursionStack.remove(node);
        return false;
    }
}