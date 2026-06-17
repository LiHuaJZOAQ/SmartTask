package com.smarttask.entity;

import com.baomidou.mybatisplus.annotation.*;
import java.time.LocalDateTime;

@TableName("sub_task_dependencies")
public class SubTaskDependency {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long subTaskId;
    private Long prereqSubTaskId;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getSubTaskId() { return subTaskId; }
    public void setSubTaskId(Long subTaskId) { this.subTaskId = subTaskId; }
    public Long getPrereqSubTaskId() { return prereqSubTaskId; }
    public void setPrereqSubTaskId(Long prereqSubTaskId) { this.prereqSubTaskId = prereqSubTaskId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
