package com.example.selectcourse.config;

import com.example.selectcourse.common.RoleConstant;
import com.example.selectcourse.util.SessionUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 登录与角色鉴权拦截器：
 * 未登录或角色不匹配时，重定向回 /login。
 */
public class LoginInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        HttpSession session = request.getSession(false);
        if (session == null || !SessionUtil.isLogin(session)) {
            response.sendRedirect(request.getContextPath() + "/login");
            return false;
        }

        String path = request.getRequestURI().substring(request.getContextPath().length());
        String role = SessionUtil.getRole(session);

        if (path.startsWith("/student/") && !RoleConstant.STUDENT.equals(role)) {
            response.sendRedirect(request.getContextPath() + "/login");
            return false;
        }
        if (path.startsWith("/teacher/") && !RoleConstant.TEACHER.equals(role)) {
            response.sendRedirect(request.getContextPath() + "/login");
            return false;
        }
        if (path.startsWith("/admin/") && !RoleConstant.ADMIN.equals(role)) {
            response.sendRedirect(request.getContextPath() + "/login");
            return false;
        }
        return true;
    }
}
