package com.example.selectcourse.util;

import jakarta.servlet.http.HttpSession;

/**
 * Session 会话工具：登录用户信息读写。
 */
public final class SessionUtil {

    public static final String KEY_USER_ID = "userId";
    public static final String KEY_ROLE = "role";
    public static final String KEY_NAME = "name";

    private SessionUtil() {
    }

    public static void setLoginUser(HttpSession session, Long userId, String role, String name) {
        session.setAttribute(KEY_USER_ID, userId);
        session.setAttribute(KEY_ROLE, role);
        session.setAttribute(KEY_NAME, name);
    }

    public static Long getUserId(HttpSession session) {
        Object value = session.getAttribute(KEY_USER_ID);
        return value == null ? null : Long.valueOf(value.toString());
    }

    public static String getRole(HttpSession session) {
        return (String) session.getAttribute(KEY_ROLE);
    }

    public static String getName(HttpSession session) {
        return (String) session.getAttribute(KEY_NAME);
    }

    public static boolean isLogin(HttpSession session) {
        return session.getAttribute(KEY_USER_ID) != null;
    }

    public static void clear(HttpSession session) {
        session.invalidate();
    }
}
