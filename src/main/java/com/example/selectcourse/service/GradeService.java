package com.example.selectcourse.service;

import com.example.selectcourse.entity.Grade;

import java.math.BigDecimal;
import java.util.List;

/**
 * 成绩服务：授课教师录本人课程成绩。
 */
public interface GradeService {

    void saveGrade(Long teacherId, Long courseId, Long studentId, BigDecimal score);

    Grade getByStudentAndCourse(Long studentId, Long courseId);

    List<Grade> listByStudent(Long studentId);

    List<Grade> listByCourse(Long courseId);
}
