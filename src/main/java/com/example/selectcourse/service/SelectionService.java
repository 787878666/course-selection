package com.example.selectcourse.service;

import com.example.selectcourse.entity.Selection;

import java.util.List;

/**
 * 选课服务（核心）：选课、退课、冲突检测、并发容量控制、候补转正。
 */
public interface SelectionService {

    void selectCourse(Long studentId, Long courseId);

    void dropCourse(Long studentId, Long courseId);

    List<Selection> listByStudent(Long studentId);

    List<Selection> listByCourse(Long courseId);
}
