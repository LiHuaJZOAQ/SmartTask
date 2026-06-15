package com.smarttask.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
@TableName("time_blocks")
public class TimeBlock {
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private Long userId;
    private String type; // 'recurring' or 'one-time'
    private Integer dayOfWeek; // 1-7 for Monday-Sunday
    private LocalDate date;
    private LocalTime startTime;
    private LocalTime endTime;
    
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}