package com.example.selectcourse.service;

import com.example.selectcourse.entity.User;

public interface UserService {

    /**
     * 登录校验：成功返回用户，失败返回 null。
     */
    User login(String username, String password);

    /**
     * 注册用户（BCrypt 加密密码），用户名已存在时抛 BizException。
     */
    void register(User user);

    /**
     * 用户名是否已存在。
     */
    boolean existsByUsername(String username);
}
