package com.smarttask.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("sub_task_dependencies")
public class SubTaskDependency {
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private Long subTaskId;
    private Long prereqSubTaskId;
    
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}