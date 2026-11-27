package com.example.selectcourse.service;

import com.example.selectcourse.entity.Course;

import java.util.List;

/**
 * 课程服务：增删改查、发布 / 关闭。
 */
public interface CourseService {

    Course getById(Long id);

    /**
     * 学生端可选课程列表（仅 PUBLISHED），支持按课程名 / 编号搜索。
     */
    List<Course> listPublished(String keyword);

    /**
     * 教师本人的课程列表。
     */
    List<Course> listByTeacher(Long teacherId);

    /**
     * 全部课程（管理员 / 先修课下拉等）。
     */
    List<Course> listAll();

    void create(Course course, Long teacherId);

    void update(Course course, Long teacherId);

    void delete(Long id, Long teacherId);

    void publish(Long id, Long teacherId);

    void close(Long id, Long teacherId);
}
