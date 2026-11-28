package com.example.selectcourse;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.selectcourse.common.BizException;
import com.example.selectcourse.common.RoleConstant;
import com.example.selectcourse.entity.Course;
import com.example.selectcourse.entity.CourseRule;
import com.example.selectcourse.entity.Selection;
import com.example.selectcourse.entity.User;
import com.example.selectcourse.mapper.CourseMapper;
import com.example.selectcourse.mapper.GradeMapper;
import com.example.selectcourse.mapper.RuleMapper;
import com.example.selectcourse.mapper.SelectionMapper;
import com.example.selectcourse.mapper.UserMapper;
import com.example.selectcourse.service.SelectionService;
import com.example.selectcourse.util.BcryptUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 选课核心业务测试（连真实 MySQL 的独立测试库 course_selection_test）。
 */
@SpringBootTest
class SelectionServiceTest {

    @Autowired
    private SelectionService selectionService;

    @Autowired
    private CourseMapper courseMapper;

    @Autowired
    private SelectionMapper selectionMapper;

    @Autowired
    private GradeMapper gradeMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private RuleMapper ruleMapper;

    @BeforeEach
    void setUp() {
        selectionMapper.delete(null);
        gradeMapper.delete(null);
        userMapper.delete(new LambdaQueryWrapper<User>().likeRight(User::getUsername, "tstu"));
        courseMapper.delete(new LambdaQueryWrapper<Course>().likeRight(Course::getCourseNo, "T"));

        for (Course course : courseMapper.selectList(null)) {
            course.setSelectedCount(0);
            course.setVersion(0);
            courseMapper.updateById(course);
        }

        CourseRule rule = ruleMapper.selectOne(new LambdaQueryWrapper<CourseRule>()
                .eq(CourseRule::getSemester, "2025-2026-1"));
        if (rule != null) {
            rule.setMaxCredit(new BigDecimal("25"));
            rule.setSelectStart(LocalDateTime.now().minusDays(1));
            rule.setSelectEnd(LocalDateTime.now().plusDays(30));
            rule.setDropEnd(LocalDateTime.now().plusDays(30));
            ruleMapper.updateById(rule);
        }
    }

    @Test
    void concurrentSelectShouldNotExceedCapacity() throws Exception {
        Course c005 = getByNo("C005");
        assertNotNull(c005);
        assertEquals(3, c005.getCapacity().intValue());

        int n = 5;
        List<User> students = new ArrayList<>();
        for (int i = 1; i <= n; i++) {
            students.add(createStudent("tstu" + i));
        }

        ExecutorService pool = Executors.newFixedThreadPool(n);
        CountDownLatch ready = new CountDownLatch(n);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();
        for (User student : students) {
            futures.add(pool.submit(() -> {
                ready.countDown();
                start.await();
                selectionService.selectCourse(student.getId(), c005.getId());
                return null;
            }));
        }
        ready.await();
        start.countDown();
        for (Future<?> future : futures) {
            future.get(30, TimeUnit.SECONDS);
        }
        pool.shutdown();

        Course after = courseMapper.selectById(c005.getId());
        assertTrue(after.getSelectedCount() <= after.getCapacity());
        assertEquals(3, after.getSelectedCount().intValue());

        Long selectedCount = selectionMapper.selectCount(new LambdaQueryWrapper<Selection>()
                .eq(Selection::getCourseId, c005.getId())
                .eq(Selection::getStatus, "SELECTED"));
        Long waitingCount = selectionMapper.selectCount(new LambdaQueryWrapper<Selection>()
                .eq(Selection::getCourseId, c005.getId())
                .eq(Selection::getStatus, "WAITING"));
        assertEquals(3, selectedCount.longValue());
        assertEquals(2, waitingCount.longValue());
    }

    @Test
    void shouldRejectTimeConflict() {
        User student = getByUsername("student");
        User teacher = getByUsername("teacher");

        Course conflict = new Course();
        conflict.setCourseNo("T101");
        conflict.setCourseName("冲突测试课");
        conflict.setTeacherId(teacher.getId());
        conflict.setCredit(new BigDecimal("2"));
        conflict.setCapacity(10);
        conflict.setSelectedCount(0);
        conflict.setVersion(0);
        conflict.setTimeWeek("1-16");
        conflict.setWeekday(1);
        conflict.setStartSection(1);
        conflict.setEndSection(2);
        conflict.setSemester("2025-2026-1");
        conflict.setStatus("PUBLISHED");
        conflict.setCreateTime(LocalDateTime.now());
        conflict.setUpdateTime(LocalDateTime.now());
        courseMapper.insert(conflict);

        Course c001 = getByNo("C001");
        selectionService.selectCourse(student.getId(), c001.getId());

        BizException ex = assertThrows(BizException.class,
                () -> selectionService.selectCourse(student.getId(), conflict.getId()));
        assertTrue(ex.getMessage().contains("冲突"));
    }

    @Test
    void shouldRejectCreditOverrun() {
        CourseRule rule = ruleMapper.selectOne(new LambdaQueryWrapper<CourseRule>()
                .eq(CourseRule::getSemester, "2025-2026-1"));
        rule.setMaxCredit(new BigDecimal("3"));
        ruleMapper.updateById(rule);

        User student = getByUsername("student");
        Course c001 = getByNo("C001");
        Course c002 = getByNo("C002");

        selectionService.selectCourse(student.getId(), c001.getId());
        BizException ex = assertThrows(BizException.class,
                () -> selectionService.selectCourse(student.getId(), c002.getId()));
        assertTrue(ex.getMessage().contains("学分"));
    }

    @Test
    void shouldRejectPrerequisiteNotPassed() {
        User student = getByUsername("student");
        Course c004 = getByNo("C004");
        assertNotNull(c004.getPrerequisiteId());

        BizException ex = assertThrows(BizException.class,
                () -> selectionService.selectCourse(student.getId(), c004.getId()));
        assertTrue(ex.getMessage().contains("先修"));
    }

    @Test
    void dropShouldRollbackCount() {
        User student = getByUsername("student");
        Course c003 = getByNo("C003");

        selectionService.selectCourse(student.getId(), c003.getId());
        assertEquals(1, courseMapper.selectById(c003.getId()).getSelectedCount().intValue());

        selectionService.dropCourse(student.getId(), c003.getId());
        assertEquals(0, courseMapper.selectById(c003.getId()).getSelectedCount().intValue());
        assertNull(selectionMapper.selectOne(new LambdaQueryWrapper<Selection>()
                .eq(Selection::getStudentId, student.getId())
                .eq(Selection::getCourseId, c003.getId())));
    }

    @Test
    void dropShouldPromoteEarliestWaiting() {
        User s1 = getByUsername("student");
        User s2 = getByUsername("student2");
        User s3 = getByUsername("student3");
        User s4 = createStudent("tstu4");
        Course c005 = getByNo("C005");

        selectionService.selectCourse(s1.getId(), c005.getId());
        selectionService.selectCourse(s2.getId(), c005.getId());
        selectionService.selectCourse(s3.getId(), c005.getId());
        selectionService.selectCourse(s4.getId(), c005.getId());

        assertEquals(3, courseMapper.selectById(c005.getId()).getSelectedCount().intValue());
        assertEquals("WAITING", selectionMapper.selectOne(new LambdaQueryWrapper<Selection>()
                .eq(Selection::getStudentId, s4.getId())
                .eq(Selection::getCourseId, c005.getId())).getStatus());

        selectionService.dropCourse(s1.getId(), c005.getId());

        assertNull(selectionMapper.selectOne(new LambdaQueryWrapper<Selection>()
                .eq(Selection::getStudentId, s1.getId())
                .eq(Selection::getCourseId, c005.getId())));
        assertEquals("SELECTED", selectionMapper.selectOne(new LambdaQueryWrapper<Selection>()
                .eq(Selection::getStudentId, s4.getId())
                .eq(Selection::getCourseId, c005.getId())).getStatus());
        assertEquals(3, courseMapper.selectById(c005.getId()).getSelectedCount().intValue());
    }

    private User createStudent(String username) {
        User user = new User();
        user.setUsername(username);
        user.setPassword(BcryptUtil.encode("123456"));
        user.setRole(RoleConstant.STUDENT);
        user.setName(username);
        user.setCreateTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());
        userMapper.insert(user);
        return user;
    }

    private User getByUsername(String username) {
        return userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername, username));
    }

    private Course getByNo(String courseNo) {
        return courseMapper.selectOne(new LambdaQueryWrapper<Course>().eq(Course::getCourseNo, courseNo));
    }
}
