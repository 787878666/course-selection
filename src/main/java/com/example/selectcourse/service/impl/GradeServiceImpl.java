package com.example.selectcourse.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.selectcourse.common.BizException;
import com.example.selectcourse.entity.Course;
import com.example.selectcourse.entity.Grade;
import com.example.selectcourse.mapper.CourseMapper;
import com.example.selectcourse.mapper.GradeMapper;
import com.example.selectcourse.service.GradeService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class GradeServiceImpl implements GradeService {

    private final GradeMapper gradeMapper;
    private final CourseMapper courseMapper;

    public GradeServiceImpl(GradeMapper gradeMapper, CourseMapper courseMapper) {
        this.gradeMapper = gradeMapper;
        this.courseMapper = courseMapper;
    }

    @Override
    public void saveGrade(Long teacherId, Long courseId, Long studentId, BigDecimal score) {
        Course course = courseMapper.selectById(courseId);
        if (course == null) {
            throw new BizException("课程不存在");
        }
        if (teacherId == null || !teacherId.equals(course.getTeacherId())) {
            throw new BizException("只能录入本人课程的成绩");
        }
        if (score == null || score.compareTo(BigDecimal.ZERO) < 0
                || score.compareTo(new BigDecimal("100")) > 0) {
            throw new BizException("成绩必须在 0~100 之间");
        }
        Grade existing = getByStudentAndCourse(studentId, courseId);
        if (existing == null) {
            Grade grade = new Grade();
            grade.setStudentId(studentId);
            grade.setCourseId(courseId);
            grade.setScore(score);
            grade.setRecordTime(LocalDateTime.now());
            gradeMapper.insert(grade);
        } else {
            existing.setScore(score);
            existing.setRecordTime(LocalDateTime.now());
            gradeMapper.updateById(existing);
        }
    }

    @Override
    public Grade getByStudentAndCourse(Long studentId, Long courseId) {
        return gradeMapper.selectOne(new LambdaQueryWrapper<Grade>()
                .eq(Grade::getStudentId, studentId)
                .eq(Grade::getCourseId, courseId));
    }

    @Override
    public List<Grade> listByStudent(Long studentId) {
        return gradeMapper.selectList(new LambdaQueryWrapper<Grade>()
                .eq(Grade::getStudentId, studentId));
    }

    @Override
    public List<Grade> listByCourse(Long courseId) {
        return gradeMapper.selectList(new LambdaQueryWrapper<Grade>()
                .eq(Grade::getCourseId, courseId));
    }
}
