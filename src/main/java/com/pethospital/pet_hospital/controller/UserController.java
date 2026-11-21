package com.pethospital.pet_hospital.controller;

import com.pethospital.pet_hospital.common.Result;
import com.pethospital.pet_hospital.entity.User;
import com.pethospital.pet_hospital.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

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

    // 找回密码：三要素核验后重置
    @PostMapping("/forgot-password")
    public Result<String> forgotPassword(@RequestBody Map<String, String> body) {
        String msg = userService.forgotPassword(
                body.get("username"), body.get("phone"), body.get("realName"), body.get("newPassword"));
        if ("success".equals(msg)) {
            return Result.success("密码重置成功");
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

    // ================== 个人中心 ==================

    // 获取当前登录用户的完整资料（密码不返回）
    @GetMapping("/user/profile")
    public Result<User> getProfile(HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) return Result.error("请先登录");

        User user = userService.getById(userId);
        if (user == null) return Result.error("用户不存在");
        user.setPassword(null); // 密码不出接口
        return Result.success(user);
    }

    // 修改密码
    @PostMapping("/user/password")
    public Result<String> changePassword(@RequestBody Map<String, String> body, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) return Result.error("请先登录");

        String oldPassword = body.get("oldPassword");
        String newPassword = body.get("newPassword");
        if (newPassword == null || newPassword.trim().isEmpty()) {
            return Result.error("新密码不能为空");
        }
        if (newPassword.length() < 6) {
            return Result.error("新密码至少6位");
        }

        String msg = userService.changePassword(userId, oldPassword, newPassword);
        if ("success".equals(msg)) {
            return Result.success("密码修改成功");
        }
        return Result.error(msg);
    }

    // 修改个人资料（真实姓名、手机号）
    @PostMapping("/user/profile/update")
    public Result<String> updateProfile(@RequestBody Map<String, String> body, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) return Result.error("请先登录");

        String msg = userService.updateProfile(userId, body.get("username"), body.get("realName"), body.get("phone"));
        if ("success".equals(msg)) {
            // 同步 Session，避免页面显示过期
            User user = userService.getById(userId);
            session.setAttribute("realName", user.getRealName());
            session.setAttribute("username", user.getUsername());
            return Result.success("资料修改成功");
        }
        return Result.error(msg);
    }

    // ================== 管理员用户管理（/api/admin/** 由拦截器限制仅 ADMIN） ==================

    // 用户列表（密码不返回）
    @GetMapping("/admin/user/list")
    public Result<List<User>> listUsers() {
        List<User> list = userService.listAll();
        list.forEach(u -> u.setPassword(null));
        return Result.success(list);
    }

    // 新增用户（管理员可添加医生/管理员/宠物主人）
    @PostMapping("/admin/user/add")
    public Result<String> addUser(@RequestBody User user) {
        String msg = userService.addUserByAdmin(user);
        if ("success".equals(msg)) {
            return Result.success("添加成功");
        }
        return Result.error(msg);
    }

    // 删除用户（不能删自己）
    @GetMapping("/admin/user/delete/{id}")
    public Result<String> deleteUser(@PathVariable Long id, HttpSession session) {
        Long currentUserId = (Long) session.getAttribute("userId");
        String msg = userService.deleteUser(id, currentUserId);
        if ("success".equals(msg)) {
            return Result.success("删除成功");
        }
        return Result.error(msg);
    }

    // 管理员重置某用户的密码（用户忘记密码时使用）
    @PostMapping("/admin/user/reset-password")
    public Result<String> resetPassword(@RequestBody Map<String, String> body) {
        String idStr = body.get("id");
        if (idStr == null || idStr.trim().isEmpty()) {
            return Result.error("请指定用户");
        }
        Long id;
        try {
            id = Long.parseLong(idStr.trim());
        } catch (NumberFormatException e) {
            return Result.error("用户ID格式错误");
        }
        String msg = userService.resetPassword(id, body.get("newPassword"));
        if ("success".equals(msg)) {
            return Result.success("密码已重置");
        }
        return Result.error(msg);
    }
}
