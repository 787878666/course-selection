package com.example.selectcourse.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.example.selectcourse.common.BizException;
import com.example.selectcourse.entity.Course;
import com.example.selectcourse.entity.Selection;
import com.example.selectcourse.mapper.CourseMapper;
import com.example.selectcourse.mapper.SelectionMapper;
import com.example.selectcourse.service.CourseService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class CourseServiceImpl implements CourseService {

    private final CourseMapper courseMapper;
    private final SelectionMapper selectionMapper;

    public CourseServiceImpl(CourseMapper courseMapper, SelectionMapper selectionMapper) {
        this.courseMapper = courseMapper;
        this.selectionMapper = selectionMapper;
    }

    @Override
    public Course getById(Long id) {
        return courseMapper.selectById(id);
    }

    @Override
    public List<Course> listPublished(String keyword) {
        LambdaQueryWrapper<Course> wrapper = new LambdaQueryWrapper<Course>()
                .eq(Course::getStatus, "PUBLISHED")
                .orderByAsc(Course::getCourseNo);
        if (keyword != null && !keyword.isBlank()) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(Course::getCourseName, kw).or().like(Course::getCourseNo, kw));
        }
        return courseMapper.selectList(wrapper);
    }

    @Override
    public List<Course> listByTeacher(Long teacherId) {
        return courseMapper.selectList(new LambdaQueryWrapper<Course>()
                .eq(Course::getTeacherId, teacherId)
                .orderByAsc(Course::getCourseNo));
    }

    @Override
    public List<Course> listAll() {
        return courseMapper.selectList(new LambdaQueryWrapper<Course>().orderByAsc(Course::getCourseNo));
    }

    @Override
    public void create(Course course, Long teacherId) {
        if (teacherId == null) {
            throw new BizException("请先登录");
        }
        if (course.getCourseNo() == null || course.getCourseNo().isBlank()) {
            throw new BizException("课程编号不能为空");
        }
        if (course.getCourseName() == null || course.getCourseName().isBlank()) {
            throw new BizException("课程名称不能为空");
        }
        Long dup = courseMapper.selectCount(new LambdaQueryWrapper<Course>()
                .eq(Course::getCourseNo, course.getCourseNo()));
        if (dup != null && dup > 0) {
            throw new BizException("课程编号已存在");
        }
        course.setId(null);
        course.setTeacherId(teacherId);
        course.setSelectedCount(0);
        course.setVersion(0);
        course.setStatus("DRAFT");
        course.setCreateTime(LocalDateTime.now());
        course.setUpdateTime(LocalDateTime.now());
        courseMapper.insert(course);
    }

    @Override
    public void update(Course course, Long teacherId) {
        Course existing = requireOwnCourse(course.getId(), teacherId);
        if (course.getCourseNo() == null || course.getCourseNo().isBlank()) {
            throw new BizException("课程编号不能为空");
        }
        if (course.getCourseName() == null || course.getCourseName().isBlank()) {
            throw new BizException("课程名称不能为空");
        }
        if (course.getCapacity() != null && existing.getSelectedCount() != null
                && course.getCapacity() < existing.getSelectedCount()) {
            throw new BizException("容量不能小于已选人数");
        }
        Long dup = courseMapper.selectCount(new LambdaQueryWrapper<Course>()
                .eq(Course::getCourseNo, course.getCourseNo())
                .ne(Course::getId, course.getId()));
        if (dup != null && dup > 0) {
            throw new BizException("课程编号已存在");
        }
        courseMapper.update(null, new LambdaUpdateWrapper<Course>()
                .eq(Course::getId, course.getId())
                .set(Course::getCourseNo, course.getCourseNo())
                .set(Course::getCourseName, course.getCourseName())
                .set(Course::getCredit, course.getCredit())
                .set(Course::getCapacity, course.getCapacity())
                .set(Course::getTimeWeek, course.getTimeWeek())
                .set(Course::getWeekday, course.getWeekday())
                .set(Course::getStartSection, course.getStartSection())
                .set(Course::getEndSection, course.getEndSection())
                .set(Course::getSemester, course.getSemester())
                .set(Course::getLocation, course.getLocation())
                .set(Course::getPrerequisiteId, course.getPrerequisiteId())
                .set(Course::getDescription, course.getDescription())
                .set(Course::getUpdateTime, LocalDateTime.now()));
    }

    @Override
    public void delete(Long id, Long teacherId) {
        requireOwnCourse(id, teacherId);
        Long selCount = selectionMapper.selectCount(new LambdaQueryWrapper<Selection>()
                .eq(Selection::getCourseId, id));
        if (selCount != null && selCount > 0) {
            throw new BizException("已有学生选课或候补，不能删除");
        }
        Long refCount = courseMapper.selectCount(new LambdaQueryWrapper<Course>()
                .eq(Course::getPrerequisiteId, id));
        if (refCount != null && refCount > 0) {
            throw new BizException("该课程被其他课程设为先修课，不能删除");
        }
        courseMapper.deleteById(id);
    }

    @Override
    public void publish(Long id, Long teacherId) {
        requireOwnCourse(id, teacherId);
        updateStatus(id, "PUBLISHED");
    }

    @Override
    public void close(Long id, Long teacherId) {
        requireOwnCourse(id, teacherId);
        updateStatus(id, "CLOSED");
    }

    private Course requireOwnCourse(Long id, Long teacherId) {
        Course course = courseMapper.selectById(id);
        if (course == null) {
            throw new BizException("课程不存在");
        }
        if (teacherId == null || !teacherId.equals(course.getTeacherId())) {
            throw new BizException("无权操作该课程");
        }
        return course;
    }

    private void updateStatus(Long id, String status) {
        courseMapper.update(null, new LambdaUpdateWrapper<Course>()
                .eq(Course::getId, id)
                .set(Course::getStatus, status)
                .set(Course::getUpdateTime, LocalDateTime.now()));
    }
}
