package com.example.selectcourse.controller;

import com.example.selectcourse.common.BizException;
import com.example.selectcourse.entity.Course;
import com.example.selectcourse.entity.Grade;
import com.example.selectcourse.entity.Selection;
import com.example.selectcourse.entity.User;
import com.example.selectcourse.service.CourseService;
import com.example.selectcourse.service.GradeService;
import com.example.selectcourse.service.LogService;
import com.example.selectcourse.service.SelectionService;
import com.example.selectcourse.service.UserService;
import com.example.selectcourse.util.SessionUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/teacher")
public class TeacherController {

    private final CourseService courseService;
    private final SelectionService selectionService;
    private final GradeService gradeService;
    private final UserService userService;
    private final LogService logService;

    public TeacherController(CourseService courseService, SelectionService selectionService,
                             GradeService gradeService, UserService userService, LogService logService) {
        this.courseService = courseService;
        this.selectionService = selectionService;
        this.gradeService = gradeService;
        this.userService = userService;
        this.logService = logService;
    }

    @GetMapping("/index")
    public String index(HttpSession session, Model model) {
        Long teacherId = SessionUtil.getUserId(session);
        model.addAttribute("courses", courseService.listByTeacher(teacherId));
        return "teacher/index";
    }

    @GetMapping("/course")
    public String courseForm(Model model) {
        Course course = new Course();
        course.setSemester("2025-2026-1");
        model.addAttribute("course", course);
        model.addAttribute("allCourses", courseService.listAll());
        return "teacher/course-form";
    }

    @PostMapping("/course")
    public String saveCourse(@ModelAttribute Course course, HttpSession session, RedirectAttributes ra) {
        Long teacherId = SessionUtil.getUserId(session);
        try {
            if (course.getId() != null) {
                courseService.update(course, teacherId);
                ra.addFlashAttribute("success", "课程已更新");
            } else {
                courseService.create(course, teacherId);
                ra.addFlashAttribute("success", "课程已创建");
            }
        } catch (BizException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/teacher/index";
    }

    @GetMapping("/course/{id}/edit")
    public String editForm(@PathVariable Long id, HttpSession session, Model model, RedirectAttributes ra) {
        Long teacherId = SessionUtil.getUserId(session);
        Course course = courseService.getById(id);
        if (course == null || !teacherId.equals(course.getTeacherId())) {
            ra.addFlashAttribute("error", "无权操作该课程");
            return "redirect:/teacher/index";
        }
        model.addAttribute("course", course);
        model.addAttribute("allCourses", courseService.listAll());
        return "teacher/course-form";
    }

    @PostMapping("/course/{id}/publish")
    public String publish(@PathVariable Long id, HttpSession session, RedirectAttributes ra) {
        Long teacherId = SessionUtil.getUserId(session);
        try {
            courseService.publish(id, teacherId);
            ra.addFlashAttribute("success", "课程已发布");
        } catch (BizException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/teacher/index";
    }

    @PostMapping("/course/{id}/close")
    public String close(@PathVariable Long id, HttpSession session, RedirectAttributes ra) {
        Long teacherId = SessionUtil.getUserId(session);
        try {
            courseService.close(id, teacherId);
            ra.addFlashAttribute("success", "课程已关闭");
        } catch (BizException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/teacher/index";
    }

    @PostMapping("/course/{id}/delete")
    public String delete(@PathVariable Long id, HttpSession session, RedirectAttributes ra) {
        Long teacherId = SessionUtil.getUserId(session);
        try {
            courseService.delete(id, teacherId);
            ra.addFlashAttribute("success", "课程已删除");
        } catch (BizException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/teacher/index";
    }

    @GetMapping("/course/{id}/students")
    public String students(@PathVariable Long id, HttpSession session, Model model, RedirectAttributes ra) {
        Long teacherId = SessionUtil.getUserId(session);
        Course course = courseService.getById(id);
        if (course == null || !teacherId.equals(course.getTeacherId())) {
            ra.addFlashAttribute("error", "无权操作该课程");
            return "redirect:/teacher/index";
        }
        List<Selection> selections = selectionService.listByCourse(id);
        Map<Long, User> userMap = new HashMap<>();
        for (Selection s : selections) {
            User user = userService.getById(s.getStudentId());
            if (user != null) {
                userMap.put(user.getId(), user);
            }
        }
        model.addAttribute("course", course);
        model.addAttribute("selections", selections);
        model.addAttribute("userMap", userMap);
        return "teacher/course-students";
    }

    @GetMapping("/course/{id}/grades")
    public String gradesForm(@PathVariable Long id, HttpSession session, Model model, RedirectAttributes ra) {
        Long teacherId = SessionUtil.getUserId(session);
        Course course = courseService.getById(id);
        if (course == null || !teacherId.equals(course.getTeacherId())) {
            ra.addFlashAttribute("error", "无权操作该课程");
            return "redirect:/teacher/index";
        }
        List<Selection> selections = selectionService.listByCourse(id).stream()
                .filter(s -> "SELECTED".equals(s.getStatus()))
                .collect(Collectors.toList());
        Map<Long, User> userMap = new HashMap<>();
        Map<Long, Grade> gradeMap = new HashMap<>();
        for (Selection s : selections) {
            User user = userService.getById(s.getStudentId());
            if (user != null) {
                userMap.put(user.getId(), user);
            }
        }
        for (Grade grade : gradeService.listByCourse(id)) {
            gradeMap.put(grade.getStudentId(), grade);
        }
        model.addAttribute("course", course);
        model.addAttribute("selections", selections);
        model.addAttribute("userMap", userMap);
        model.addAttribute("gradeMap", gradeMap);
        return "teacher/course-grades";
    }

    @PostMapping("/course/{id}/grades")
    public String saveGrades(@PathVariable Long id,
                             @RequestParam(required = false) List<Long> studentIds,
                             @RequestParam(required = false) List<String> scores,
                             HttpSession session, HttpServletRequest request, RedirectAttributes ra) {
        Long teacherId = SessionUtil.getUserId(session);
        int saved = 0;
        try {
            if (studentIds != null) {
                for (int i = 0; i < studentIds.size(); i++) {
                    String scoreStr = scores != null && i < scores.size() ? scores.get(i) : null;
                    if (scoreStr == null || scoreStr.isBlank()) {
                        continue;
                    }
                    BigDecimal score = new BigDecimal(scoreStr.trim());
                    gradeService.saveGrade(teacherId, id, studentIds.get(i), score);
                    saved++;
                }
            }
            if (saved > 0) {
                logService.log(teacherId, "录入成绩", "课程 ID=" + id + "，共 " + saved + " 条",
                        request.getRemoteAddr());
                ra.addFlashAttribute("success", "已保存 " + saved + " 条成绩");
            } else {
                ra.addFlashAttribute("error", "未填写有效成绩");
            }
        } catch (BizException e) {
            ra.addFlashAttribute("error", e.getMessage());
        } catch (NumberFormatException e) {
            ra.addFlashAttribute("error", "成绩格式不正确");
        }
        return "redirect:/teacher/course/" + id + "/grades";
    }
}
