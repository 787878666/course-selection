package com.example.selectcourse.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.selectcourse.common.BizException;
import com.example.selectcourse.entity.Course;
import com.example.selectcourse.entity.CourseRule;
import com.example.selectcourse.entity.Grade;
import com.example.selectcourse.entity.Selection;
import com.example.selectcourse.mapper.CourseMapper;
import com.example.selectcourse.mapper.GradeMapper;
import com.example.selectcourse.mapper.RuleMapper;
import com.example.selectcourse.mapper.SelectionMapper;
import com.example.selectcourse.service.SelectionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class SelectionServiceImpl implements SelectionService {

    private static final String SELECTED = "SELECTED";
    private static final String WAITING = "WAITING";
    private static final int MAX_RETRY = 10;

    private final SelectionMapper selectionMapper;
    private final CourseMapper courseMapper;
    private final GradeMapper gradeMapper;
    private final RuleMapper ruleMapper;

    public SelectionServiceImpl(SelectionMapper selectionMapper, CourseMapper courseMapper,
                                GradeMapper gradeMapper, RuleMapper ruleMapper) {
        this.selectionMapper = selectionMapper;
        this.courseMapper = courseMapper;
        this.gradeMapper = gradeMapper;
        this.ruleMapper = ruleMapper;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void selectCourse(Long studentId, Long courseId) {
        Course course = courseMapper.selectById(courseId);
        if (course == null) {
            throw new BizException("课程不存在");
        }
        CourseRule rule = getRule(course.getSemester());
        LocalDateTime now = LocalDateTime.now();

        // 1. 时间窗口
        if (now.isBefore(rule.getSelectStart()) || now.isAfter(rule.getSelectEnd())) {
            throw new BizException("不在选课时间范围内");
        }
        // 2. 课程状态
        if (!"PUBLISHED".equals(course.getStatus())) {
            throw new BizException("课程未开放选课");
        }
        // 3. 未重复选
        Long dup = selectionMapper.selectCount(new LambdaQueryWrapper<Selection>()
                .eq(Selection::getStudentId, studentId)
                .eq(Selection::getCourseId, courseId));
        if (dup != null && dup > 0) {
            throw new BizException("已选过该课程");
        }
        // 4. 时间冲突
        checkTimeConflict(studentId, course);
        // 5. 先修课
        checkPrerequisite(studentId, course);
        // 6. 学分上限
        checkCreditLimit(studentId, course, rule);

        // 乐观锁占座，失败则进入候补
        boolean incremented = incrementWithRetry(courseId);
        insertSelection(studentId, courseId, incremented ? SELECTED : WAITING);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void dropCourse(Long studentId, Long courseId) {
        Selection sel = selectionMapper.selectOne(new LambdaQueryWrapper<Selection>()
                .eq(Selection::getStudentId, studentId)
                .eq(Selection::getCourseId, courseId));
        if (sel == null) {
            throw new BizException("未选该课程");
        }
        Course course = courseMapper.selectById(courseId);
        if (course == null) {
            throw new BizException("课程不存在");
        }
        CourseRule rule = getRule(course.getSemester());
        if (LocalDateTime.now().isAfter(rule.getDropEnd())) {
            throw new BizException("已过退课截止时间");
        }

        boolean wasSelected = SELECTED.equals(sel.getStatus());
        selectionMapper.deleteById(sel.getId());

        if (!wasSelected) {
            // 退候补，不影响容量
            return;
        }

        // 乐观锁回滚容量
        decrementWithRetry(courseId);
        // 若有候补，最早者转正并占回一个容量
        promoteEarliestWaiting(courseId);
    }

    @Override
    public List<Selection> listByStudent(Long studentId) {
        return selectionMapper.selectList(new LambdaQueryWrapper<Selection>()
                .eq(Selection::getStudentId, studentId)
                .orderByAsc(Selection::getCreateTime));
    }

    @Override
    public List<Selection> listByCourse(Long courseId) {
        return selectionMapper.selectList(new LambdaQueryWrapper<Selection>()
                .eq(Selection::getCourseId, courseId)
                .orderByAsc(Selection::getCreateTime));
    }

    private void checkTimeConflict(Long studentId, Course target) {
        List<Selection> selected = listSelected(studentId);
        for (Selection s : selected) {
            Course c = courseMapper.selectById(s.getCourseId());
            if (c == null) {
                continue;
            }
            if (c.getWeekday().equals(target.getWeekday())
                    && target.getStartSection() <= c.getEndSection()
                    && target.getEndSection() >= c.getStartSection()) {
                throw new BizException("与课程「" + c.getCourseName() + "」时间冲突");
            }
        }
    }

    private void checkPrerequisite(Long studentId, Course target) {
        if (target.getPrerequisiteId() == null) {
            return;
        }
        Grade grade = gradeMapper.selectOne(new LambdaQueryWrapper<Grade>()
                .eq(Grade::getStudentId, studentId)
                .eq(Grade::getCourseId, target.getPrerequisiteId()));
        if (grade == null || grade.getScore() == null
                || grade.getScore().compareTo(new BigDecimal("60")) < 0) {
            Course prereq = courseMapper.selectById(target.getPrerequisiteId());
            String name = prereq == null ? "先修课程" : prereq.getCourseName();
            throw new BizException("未通过先修课程「" + name + "」");
        }
    }

    private void checkCreditLimit(Long studentId, Course target, CourseRule rule) {
        BigDecimal current = sumSelectedCredits(studentId);
        BigDecimal after = current.add(target.getCredit() == null ? BigDecimal.ZERO : target.getCredit());
        if (after.compareTo(rule.getMaxCredit()) > 0) {
            throw new BizException("超出本学期学分上限（当前 " + current + " + 本课 "
                    + target.getCredit() + " > " + rule.getMaxCredit() + "）");
        }
    }

    private BigDecimal sumSelectedCredits(Long studentId) {
        BigDecimal sum = BigDecimal.ZERO;
        for (Selection s : listSelected(studentId)) {
            Course c = courseMapper.selectById(s.getCourseId());
            if (c != null && c.getCredit() != null) {
                sum = sum.add(c.getCredit());
            }
        }
        return sum;
    }

    private List<Selection> listSelected(Long studentId) {
        return selectionMapper.selectList(new LambdaQueryWrapper<Selection>()
                .eq(Selection::getStudentId, studentId)
                .eq(Selection::getStatus, SELECTED));
    }

    private CourseRule getRule(String semester) {
        CourseRule rule = ruleMapper.selectOne(new LambdaQueryWrapper<CourseRule>()
                .eq(CourseRule::getSemester, semester));
        if (rule == null) {
            throw new BizException("未配置本学期选课规则");
        }
        return rule;
    }

    private void insertSelection(Long studentId, Long courseId, String status) {
        Selection s = new Selection();
        s.setStudentId(studentId);
        s.setCourseId(courseId);
        s.setStatus(status);
        s.setCreateTime(LocalDateTime.now());
        s.setUpdateTime(LocalDateTime.now());
        selectionMapper.insert(s);
    }

    private boolean incrementWithRetry(Long courseId) {
        for (int i = 0; i < MAX_RETRY; i++) {
            Course c = courseMapper.selectById(courseId);
            int rows = courseMapper.incrementSelectedCount(courseId, c.getVersion());
            if (rows > 0) {
                return true;
            }
            if (c.getSelectedCount() >= c.getCapacity()) {
                return false;
            }
        }
        return false;
    }

    private void decrementWithRetry(Long courseId) {
        for (int i = 0; i < MAX_RETRY; i++) {
            Course c = courseMapper.selectById(courseId);
            if (c.getSelectedCount() <= 0) {
                return;
            }
            int rows = courseMapper.decrementSelectedCount(courseId, c.getVersion());
            if (rows > 0) {
                return;
            }
        }
    }

    private void promoteEarliestWaiting(Long courseId) {
        Selection waiting = selectionMapper.selectList(new LambdaQueryWrapper<Selection>()
                        .eq(Selection::getCourseId, courseId)
                        .eq(Selection::getStatus, WAITING)
                        .orderByAsc(Selection::getCreateTime)
                        .orderByAsc(Selection::getId))
                .stream().findFirst().orElse(null);
        if (waiting == null) {
            return;
        }
        int rows = selectionMapper.promoteWaiting(waiting.getId());
        if (rows > 0 && !incrementWithRetry(courseId)) {
            // 占座失败（空位被并发抢走或重试耗尽），回退候补状态，避免状态与人数不一致
            selectionMapper.demoteWaiting(waiting.getId());
        }
    }
}
