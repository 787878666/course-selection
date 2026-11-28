package com.example.selectcourse.controller;

import com.example.selectcourse.common.BizException;
import com.example.selectcourse.common.RoleConstant;
import com.example.selectcourse.entity.Course;
import com.example.selectcourse.entity.CourseRule;
import com.example.selectcourse.entity.User;
import com.example.selectcourse.service.AnnouncementService;
import com.example.selectcourse.service.CourseService;
import com.example.selectcourse.service.LogService;
import com.example.selectcourse.service.RuleService;
import com.example.selectcourse.service.UserService;
import com.example.selectcourse.util.SessionUtil;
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
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private static final DateTimeFormatter INPUT_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    private final UserService userService;
    private final CourseService courseService;
    private final RuleService ruleService;
    private final AnnouncementService announcementService;
    private final LogService logService;

    public AdminController(UserService userService, CourseService courseService, RuleService ruleService,
                           AnnouncementService announcementService, LogService logService) {
        this.userService = userService;
        this.courseService = courseService;
        this.ruleService = ruleService;
        this.announcementService = announcementService;
        this.logService = logService;
    }

    @GetMapping("/index")
    public String index(Model model) {
        model.addAttribute("announcements", announcementService.listAll());
        model.addAttribute("logs", logService.listRecent(10));
        model.addAttribute("courseCount", courseService.listAll().size());
        model.addAttribute("userCount", userService.listAll().size());
        return "admin/index";
    }

    @GetMapping("/users")
    public String users(Model model) {
        model.addAttribute("users", userService.listAll());
        return "admin/users";
    }

    @PostMapping("/users")
    public String createUser(@ModelAttribute User user, RedirectAttributes ra) {
        try {
            if (user.getRole() == null || !isValidRole(user.getRole())) {
                ra.addFlashAttribute("error", "角色不合法");
                return "redirect:/admin/users";
            }
            userService.register(user);
            ra.addFlashAttribute("success", "用户已创建");
        } catch (BizException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/users";
    }

    @GetMapping("/rules")
    public String rules(@RequestParam(required = false) Long edit, Model model) {
        List<CourseRule> rules = ruleService.listAll();
        CourseRule form = null;
        if (edit != null) {
            form = rules.stream().filter(r -> r.getId().equals(edit)).findFirst().orElse(null);
        }
        model.addAttribute("rules", rules);
        model.addAttribute("form", form);
        model.addAttribute("startStr", form == null ? "" : form.getSelectStart().format(INPUT_FORMAT));
        model.addAttribute("endStr", form == null ? "" : form.getSelectEnd().format(INPUT_FORMAT));
        model.addAttribute("dropStr", form == null ? "" : form.getDropEnd().format(INPUT_FORMAT));
        return "admin/rules";
    }

    @PostMapping("/rules")
    public String saveRule(@RequestParam(required = false) Long id,
                           @RequestParam String semester,
                           @RequestParam String maxCredit,
                           @RequestParam String selectStart,
                           @RequestParam String selectEnd,
                           @RequestParam String dropEnd,
                           RedirectAttributes ra) {
        try {
            CourseRule rule = new CourseRule();
            rule.setId(id);
            rule.setSemester(semester.trim());
            rule.setMaxCredit(new BigDecimal(maxCredit.trim()));
            rule.setSelectStart(parseDateTime(selectStart));
            rule.setSelectEnd(parseDateTime(selectEnd));
            rule.setDropEnd(parseDateTime(dropEnd));
            ruleService.saveOrUpdate(rule);
            ra.addFlashAttribute("success", "选课规则已保存");
        } catch (BizException | NumberFormatException e) {
            ra.addFlashAttribute("error", "规则保存失败：" + e.getMessage());
        }
        return "redirect:/admin/rules";
    }

    @GetMapping("/stats")
    public String stats(Model model) {
        List<Course> courses = courseService.listAll();
        int totalSelected = courses.stream()
                .mapToInt(c -> c.getSelectedCount() == null ? 0 : c.getSelectedCount()).sum();
        int totalCapacity = courses.stream()
                .mapToInt(c -> c.getCapacity() == null ? 0 : c.getCapacity()).sum();
        long studentCount = userService.listAll().stream()
                .filter(u -> RoleConstant.STUDENT.equals(u.getRole())).count();
        model.addAttribute("courses", courses);
        model.addAttribute("totalSelected", totalSelected);
        model.addAttribute("totalCapacity", totalCapacity);
        model.addAttribute("totalCourses", courses.size());
        model.addAttribute("studentCount", studentCount);
        return "admin/stats";
    }

    @PostMapping("/announcement")
    public String createAnnouncement(@RequestParam String title,
                                     @RequestParam(required = false) String content,
                                     HttpSession session, RedirectAttributes ra) {
        Long publisherId = SessionUtil.getUserId(session);
        try {
            announcementService.create(title, content, publisherId);
            ra.addFlashAttribute("success", "公告已发布");
        } catch (BizException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/index";
    }

    @PostMapping("/announcement/{id}/delete")
    public String deleteAnnouncement(@PathVariable Long id, RedirectAttributes ra) {
        announcementService.delete(id);
        ra.addFlashAttribute("success", "公告已删除");
        return "redirect:/admin/index";
    }

    private boolean isValidRole(String role) {
        return RoleConstant.STUDENT.equals(role)
                || RoleConstant.TEACHER.equals(role)
                || RoleConstant.ADMIN.equals(role);
    }

    private LocalDateTime parseDateTime(String value) {
        if (value == null || value.isBlank()) {
            throw new BizException("时间不能为空");
        }
        return LocalDateTime.parse(value.trim().replace(" ", "T"));
    }
}
