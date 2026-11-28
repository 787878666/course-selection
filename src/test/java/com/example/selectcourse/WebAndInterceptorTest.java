package com.example.selectcourse;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 登录鉴权与主要页面渲染冒烟测试。
 */
@SpringBootTest
@AutoConfigureMockMvc
class WebAndInterceptorTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void unauthenticatedShouldRedirectToLogin() throws Exception {
        mockMvc.perform(get("/student/index"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void studentPagesShouldRender() throws Exception {
        mockMvc.perform(get("/student/index")
                        .sessionAttr("userId", 999L)
                        .sessionAttr("role", "STUDENT")
                        .sessionAttr("name", "测试学生"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/student/my-courses")
                        .sessionAttr("userId", 999L)
                        .sessionAttr("role", "STUDENT")
                        .sessionAttr("name", "测试学生"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/student/my-grades")
                        .sessionAttr("userId", 999L)
                        .sessionAttr("role", "STUDENT")
                        .sessionAttr("name", "测试学生"))
                .andExpect(status().isOk());
    }

    @Test
    void teacherPagesShouldRender() throws Exception {
        mockMvc.perform(get("/teacher/index")
                        .sessionAttr("userId", 888L)
                        .sessionAttr("role", "TEACHER")
                        .sessionAttr("name", "测试教师"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/teacher/course")
                        .sessionAttr("userId", 888L)
                        .sessionAttr("role", "TEACHER")
                        .sessionAttr("name", "测试教师"))
                .andExpect(status().isOk());
    }

    @Test
    void adminPagesShouldRender() throws Exception {
        mockMvc.perform(get("/admin/index")
                        .sessionAttr("userId", 777L)
                        .sessionAttr("role", "ADMIN")
                        .sessionAttr("name", "测试管理员"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/admin/users")
                        .sessionAttr("userId", 777L)
                        .sessionAttr("role", "ADMIN")
                        .sessionAttr("name", "测试管理员"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/admin/rules")
                        .sessionAttr("userId", 777L)
                        .sessionAttr("role", "ADMIN")
                        .sessionAttr("name", "测试管理员"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/admin/stats")
                        .sessionAttr("userId", 777L)
                        .sessionAttr("role", "ADMIN")
                        .sessionAttr("name", "测试管理员"))
                .andExpect(status().isOk());
    }
}
