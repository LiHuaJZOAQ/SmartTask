package com.smarttask.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("sub_tasks")
public class SubTask {
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private Long parentTaskId;
    private Long userId;
    private String title;
    private Integer estimatedDuration;
    private Integer priority;
    private String status;
    
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
    
    private LocalDateTime completedAt;
}