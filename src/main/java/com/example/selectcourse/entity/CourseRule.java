package com.example.selectcourse.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("t_course_rule")
public class CourseRule {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String semester;

    private BigDecimal maxCredit;

    private LocalDateTime selectStart;

    private LocalDateTime selectEnd;

    private LocalDateTime dropEnd;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
