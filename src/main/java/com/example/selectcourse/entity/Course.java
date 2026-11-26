package com.example.selectcourse.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("t_course")
public class Course {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String courseNo;

    private String courseName;

    private Long teacherId;

    private BigDecimal credit;

    private Integer capacity;

    private Integer selectedCount;

    private Integer version;

    private String timeWeek;

    private Integer weekday;

    private Integer startSection;

    private Integer endSection;

    private String semester;

    private String location;

    private Long prerequisiteId;

    private String status;

    private String description;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
