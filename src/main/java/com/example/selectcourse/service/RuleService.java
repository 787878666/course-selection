package com.example.selectcourse.service;

import com.example.selectcourse.entity.CourseRule;

import java.util.List;

/**
 * 选课规则服务。
 */
public interface RuleService {

    CourseRule getBySemester(String semester);

    List<CourseRule> listAll();

    void saveOrUpdate(CourseRule rule);
}
