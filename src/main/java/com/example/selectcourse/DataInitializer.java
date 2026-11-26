package com.example.selectcourse;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.selectcourse.common.RoleConstant;
import com.example.selectcourse.entity.Course;
import com.example.selectcourse.entity.CourseRule;
import com.example.selectcourse.entity.User;
import com.example.selectcourse.mapper.CourseMapper;
import com.example.selectcourse.mapper.RuleMapper;
import com.example.selectcourse.mapper.UserMapper;
import com.example.selectcourse.util.BcryptUtil;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 首次启动初始化默认数据（幂等，已存在则跳过）。
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final String SEMESTER = "2025-2026-1";

    private final UserMapper userMapper;
    private final CourseMapper courseMapper;
    private final RuleMapper ruleMapper;

    public DataInitializer(UserMapper userMapper, CourseMapper courseMapper, RuleMapper ruleMapper) {
        this.userMapper = userMapper;
        this.courseMapper = courseMapper;
        this.ruleMapper = ruleMapper;
    }

    @Override
    public void run(String... args) {
        initUsers();
        initCourses();
        initRule();
    }

    private void initUsers() {
        createUserIfAbsent("admin", "admin123", RoleConstant.ADMIN, "系统管理员", null, null, null, "admin@example.com");
        createUserIfAbsent("teacher", "teacher123", RoleConstant.TEACHER, "张老师", null, "T001", "13800000001", "teacher@example.com");
        createUserIfAbsent("student", "student123", RoleConstant.STUDENT, "林锐智", "2023280001", null, "13800000002", "student@example.com");
        createUserIfAbsent("student2", "student123", RoleConstant.STUDENT, "李同学", "2023280002", null, null, null);
        createUserIfAbsent("student3", "student123", RoleConstant.STUDENT, "王同学", "2023280003", null, null, null);
    }

    private void createUserIfAbsent(String username, String rawPassword, String role, String name,
                                    String studentNo, String teacherNo, String phone, String email) {
        Long count = userMapper.selectCount(
                new LambdaQueryWrapper<User>().eq(User::getUsername, username));
        if (count != null && count > 0) {
            return;
        }
        User user = new User();
        user.setUsername(username);
        user.setPassword(BcryptUtil.encode(rawPassword));
        user.setRole(role);
        user.setName(name);
        user.setStudentNo(studentNo);
        user.setTeacherNo(teacherNo);
        user.setPhone(phone);
        user.setEmail(email);
        user.setCreateTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());
        userMapper.insert(user);
    }

    private void initCourses() {
        Long count = courseMapper.selectCount(null);
        if (count != null && count > 0) {
            return;
        }
        User teacher = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, "teacher"));
        if (teacher == null) {
            return;
        }
        Long teacherId = teacher.getId();

        // 数据结构作为“数据库原理”的先修课，先插入以获取 id
        Course dataStructure = buildCourse("C001", "数据结构", teacherId, "3.0", 60,
                "1-16", 1, 1, 2, "教一 101", null);
        courseMapper.insert(dataStructure);

        buildAndInsert("C002", "操作系统", teacherId, "3.0", 60, "1-16", 2, 1, 2, "教一 102", null);
        buildAndInsert("C003", "Java 程序设计", teacherId, "4.0", 40, "1-16", 3, 3, 4, "教二 201", null);
        buildAndInsert("C004", "数据库原理", teacherId, "3.0", 50, "1-16", 4, 1, 2, "教二 202", dataStructure.getId());
        buildAndInsert("C005", "并发编程实战", teacherId, "2.0", 3, "1-16", 5, 5, 6, "实验楼 301", null);
    }

    private void buildAndInsert(String courseNo, String courseName, Long teacherId, String credit,
                                int capacity, String timeWeek, int weekday, int startSection, int endSection,
                                String location, Long prerequisiteId) {
        courseMapper.insert(buildCourse(courseNo, courseName, teacherId, credit, capacity,
                timeWeek, weekday, startSection, endSection, location, prerequisiteId));
    }

    private Course buildCourse(String courseNo, String courseName, Long teacherId, String credit,
                               int capacity, String timeWeek, int weekday, int startSection, int endSection,
                               String location, Long prerequisiteId) {
        Course course = new Course();
        course.setCourseNo(courseNo);
        course.setCourseName(courseName);
        course.setTeacherId(teacherId);
        course.setCredit(new BigDecimal(credit));
        course.setCapacity(capacity);
        course.setSelectedCount(0);
        course.setVersion(0);
        course.setTimeWeek(timeWeek);
        course.setWeekday(weekday);
        course.setStartSection(startSection);
        course.setEndSection(endSection);
        course.setSemester(SEMESTER);
        course.setLocation(location);
        course.setPrerequisiteId(prerequisiteId);
        course.setStatus("PUBLISHED");
        course.setDescription(courseName + " 示例课程");
        course.setCreateTime(LocalDateTime.now());
        course.setUpdateTime(LocalDateTime.now());
        return course;
    }

    private void initRule() {
        Long count = ruleMapper.selectCount(null);
        if (count != null && count > 0) {
            return;
        }
        CourseRule rule = new CourseRule();
        rule.setSemester(SEMESTER);
        rule.setMaxCredit(new BigDecimal("25"));
        rule.setSelectStart(LocalDateTime.now().minusDays(1));
        rule.setSelectEnd(LocalDateTime.now().plusDays(30));
        rule.setDropEnd(LocalDateTime.now().plusDays(30));
        rule.setCreateTime(LocalDateTime.now());
        rule.setUpdateTime(LocalDateTime.now());
        ruleMapper.insert(rule);
    }
}
