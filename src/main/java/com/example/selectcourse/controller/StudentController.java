package com.example.selectcourse.controller;

import com.example.selectcourse.common.BizException;
import com.example.selectcourse.entity.Course;
import com.example.selectcourse.entity.CourseRule;
import com.example.selectcourse.entity.Grade;
import com.example.selectcourse.entity.Selection;
import com.example.selectcourse.service.CourseService;
import com.example.selectcourse.service.GradeService;
import com.example.selectcourse.service.LogService;
import com.example.selectcourse.service.RuleService;
import com.example.selectcourse.service.SelectionService;
import com.example.selectcourse.util.GradePointUtil;
import com.example.selectcourse.util.SessionUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/student")
public class StudentController {

    private final CourseService courseService;
    private final SelectionService selectionService;
    private final GradeService gradeService;
    private final RuleService ruleService;
    private final LogService logService;

    public StudentController(CourseService courseService, SelectionService selectionService,
                             GradeService gradeService, RuleService ruleService, LogService logService) {
        this.courseService = courseService;
        this.selectionService = selectionService;
        this.gradeService = gradeService;
        this.ruleService = ruleService;
        this.logService = logService;
    }

    @GetMapping("/index")
    public String index(@RequestParam(required = false) String keyword,
                        HttpSession session, Model model) {
        Long studentId = SessionUtil.getUserId(session);
        List<Course> courses = courseService.listPublished(keyword);
        List<Selection> selections = selectionService.listByStudent(studentId);
        Set<Long> selectedIds = selections.stream()
                .filter(s -> "SELECTED".equals(s.getStatus()))
                .map(Selection::getCourseId)
                .collect(Collectors.toSet());
        Set<Long> waitingIds = selections.stream()
                .filter(s -> "WAITING".equals(s.getStatus()))
                .map(Selection::getCourseId)
                .collect(Collectors.toSet());

        model.addAttribute("courses", courses);
        model.addAttribute("selectedIds", selectedIds);
        model.addAttribute("waitingIds", waitingIds);
        model.addAttribute("keyword", keyword);

        List<CourseRule> rules = ruleService.listAll();
        model.addAttribute("rule", rules.isEmpty() ? null : rules.get(0));
        return "student/index";
    }

    @PostMapping("/select/{courseId}")
    public String select(@PathVariable Long courseId, HttpSession session,
                         HttpServletRequest request, RedirectAttributes ra) {
        Long studentId = SessionUtil.getUserId(session);
        try {
            selectionService.selectCourse(studentId, courseId);
            logService.log(studentId, "选课", "选择课程 ID=" + courseId, request.getRemoteAddr());
            ra.addFlashAttribute("success", "选课成功");
        } catch (BizException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/student/index";
    }

    @PostMapping("/drop/{courseId}")
    public String drop(@PathVariable Long courseId, HttpSession session,
                       HttpServletRequest request, RedirectAttributes ra) {
        Long studentId = SessionUtil.getUserId(session);
        try {
            selectionService.dropCourse(studentId, courseId);
            logService.log(studentId, "退课", "退选课程 ID=" + courseId, request.getRemoteAddr());
            ra.addFlashAttribute("success", "退课成功");
        } catch (BizException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/student/my-courses";
    }

    @GetMapping("/my-courses")
    public String myCourses(HttpSession session, Model model) {
        Long studentId = SessionUtil.getUserId(session);
        List<Selection> selections = selectionService.listByStudent(studentId);
        Map<Long, Course> courseMap = new HashMap<>();
        for (Selection s : selections) {
            Course course = courseService.getById(s.getCourseId());
            if (course != null) {
                courseMap.put(course.getId(), course);
            }
        }
        model.addAttribute("selections", selections);
        model.addAttribute("courseMap", courseMap);
        return "student/my-courses";
    }

    @GetMapping("/my-grades")
    public String myGrades(HttpSession session, Model model) {
        Long studentId = SessionUtil.getUserId(session);
        List<Grade> grades = gradeService.listByStudent(studentId);
        Map<Long, Course> courseMap = new HashMap<>();
        Map<Long, Double> pointMap = new HashMap<>();
        for (Grade grade : grades) {
            Course course = courseService.getById(grade.getCourseId());
            if (course != null) {
                courseMap.put(course.getId(), course);
            }
            pointMap.put(grade.getCourseId(), GradePointUtil.convert(grade.getScore()));
        }
        model.addAttribute("grades", grades);
        model.addAttribute("courseMap", courseMap);
        model.addAttribute("pointMap", pointMap);
        return "student/my-grades";
    }
}
