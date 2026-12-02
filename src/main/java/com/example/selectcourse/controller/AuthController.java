package com.example.selectcourse.controller;

import com.example.selectcourse.common.BizException;
import com.example.selectcourse.common.RoleConstant;
import com.example.selectcourse.entity.User;
import com.example.selectcourse.service.UserService;
import com.example.selectcourse.util.SessionUtil;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 认证控制器：登录 / 注册 / 退出。
 */
@Controller
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    /**
     * 根路径入口：已登录按其角色首页跳转，未登录跳登录页。
     */
    @GetMapping("/")
    public String index(HttpSession session) {
        if (SessionUtil.isLogin(session)) {
            return "redirect:" + homePath(SessionUtil.getRole(session));
        }
        return "redirect:/login";
    }

    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    @PostMapping("/login")
    public String login(@RequestParam String username,
                        @RequestParam String password,
                        HttpSession session,
                        Model model) {
        User user = userService.login(username, password);
        if (user == null) {
            model.addAttribute("error", "用户名或密码错误");
            model.addAttribute("username", username);
            return "login";
        }
        SessionUtil.setLoginUser(session, user.getId(), user.getRole(), user.getName());
        return "redirect:" + homePath(user.getRole());
    }

    @GetMapping("/register")
    public String registerPage() {
        return "register";
    }

    @PostMapping("/register")
    public String register(@RequestParam String username,
                           @RequestParam String password,
                           @RequestParam String confirmPassword,
                           @RequestParam String role,
                           @RequestParam String name,
                           @RequestParam(required = false) String studentNo,
                           @RequestParam(required = false) String teacherNo,
                           @RequestParam(required = false) String phone,
                           @RequestParam(required = false) String email,
                           Model model) {
        if (!isValidRole(role)) {
            model.addAttribute("error", "角色不合法");
            return "register";
        }
        if (password == null || password.length() < 6) {
            model.addAttribute("error", "密码长度不能少于 6 位");
            return "register";
        }
        if (!password.equals(confirmPassword)) {
            model.addAttribute("error", "两次输入的密码不一致");
            return "register";
        }

        User user = new User();
        user.setUsername(username);
        user.setPassword(password);
        user.setRole(role);
        user.setName(name);
        user.setStudentNo(blankToNull(studentNo));
        user.setTeacherNo(blankToNull(teacherNo));
        user.setPhone(blankToNull(phone));
        user.setEmail(blankToNull(email));

        try {
            userService.register(user);
        } catch (BizException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("user", user);
            return "register";
        }
        return "redirect:/login?registered";
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        SessionUtil.clear(session);
        return "redirect:/login";
    }

    private boolean isValidRole(String role) {
        return RoleConstant.STUDENT.equals(role)
                || RoleConstant.TEACHER.equals(role)
                || RoleConstant.ADMIN.equals(role);
    }

    private String homePath(String role) {
        if (RoleConstant.TEACHER.equals(role)) {
            return "/teacher/index";
        }
        if (RoleConstant.ADMIN.equals(role)) {
            return "/admin/index";
        }
        return "/student/index";
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
