package com.pethospital.pet_hospital.controller;

import com.pethospital.pet_hospital.common.Result;
import com.pethospital.pet_hospital.entity.User;
import com.pethospital.pet_hospital.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class UserController {

    @Autowired
    private UserService userService;

    // 注册接口
    @PostMapping("/register")
    public Result<String> register(@RequestBody User user) {
        String msg = userService.register(user);
        if ("success".equals(msg)) {
            return Result.success("注册成功");
        }
        return Result.error(msg);
    }

    // 登录接口
    @PostMapping("/login")
    public Result<User> login(@RequestBody User user, HttpSession session) {
        User loginUser = userService.login(user.getUsername(), user.getPassword());
        if (loginUser != null) {
            // 登录成功，将信息存入 Session
            session.setAttribute("userId", loginUser.getId());
            session.setAttribute("role", loginUser.getRole());
            session.setAttribute("realName", loginUser.getRealName());
            return Result.success(loginUser);
        }
        return Result.error("用户名或密码错误");
    }
        // 测试拦截器接口（必须登录才能访问）
    @GetMapping("/user/info")
    public Result<Object> getUserInfo(HttpSession session) {
        return Result.success("当前登录用户ID：" + session.getAttribute("userId") + "，角色：" + session.getAttribute("role"));
    }
}