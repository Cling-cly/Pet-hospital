package com.pethospital.pet_hospital.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.pethospital.pet_hospital.entity.User;
import com.pethospital.pet_hospital.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Date;
import java.util.List;

@Service
public class UserService {

    @Autowired
    private UserMapper userMapper;

    // 注册
    public String register(User user) {
        if (user.getPassword() == null || user.getPassword().trim().length() < 6) {
            return "密码至少6位";
        }
        if (user.getPhone() != null && !user.getPhone().trim().isEmpty()
                && !user.getPhone().trim().matches("\\d{11}")) {
            return "手机号必须是11位数字";
        }
        QueryWrapper<User> query = new QueryWrapper<>();
        query.eq("username", user.getUsername());
        if (userMapper.selectOne(query) != null) {
            return "用户名已存在";
        }
        user.setRole("OWNER"); // 默认注册为宠物主人
        user.setCreateTime(new Date());
        userMapper.insert(user);
        return "success";
    }

    // 登录
    public User login(String username, String password) {
        QueryWrapper<User> query = new QueryWrapper<>();
        query.eq("username", username);
        query.eq("password", password);
        return userMapper.selectOne(query);
    }

    // 找回密码：用户名+手机号+真实姓名三要素核验
    public String forgotPassword(String username, String phone, String realName, String newPassword) {
        if (newPassword == null || newPassword.trim().length() < 6) {
            return "新密码至少6位";
        }
        QueryWrapper<User> query = new QueryWrapper<>();
        query.eq("username", username);
        User user = userMapper.selectOne(query);
        if (user == null) return "用户不存在";
        if (user.getPhone() == null || user.getPhone().trim().isEmpty()) {
            return "该账号未绑定手机号，请联系管理员重置";
        }
        if (!user.getPhone().trim().equals(phone == null ? "" : phone.trim())
                || !java.util.Objects.equals(user.getRealName(), realName)) {
            return "信息不匹配，请核对后重试";
        }
        user.setPassword(newPassword.trim());
        userMapper.updateById(user);
        return "success";
    }

    // 按 ID 查用户
    public User getById(Long id) {
        return userMapper.selectById(id);
    }

    // 修改密码：先校验旧密码
    public String changePassword(Long userId, String oldPassword, String newPassword) {
        User user = userMapper.selectById(userId);
        if (user == null) return "用户不存在";
        if (!user.getPassword().equals(oldPassword)) return "旧密码错误";
        user.setPassword(newPassword);
        userMapper.updateById(user);
        return "success";
    }

    // 修改个人资料（用户名、真实姓名、手机号）
    public String updateProfile(Long userId, String username, String realName, String phone) {
        User user = userMapper.selectById(userId);
        if (user == null) return "用户不存在";
        if (username != null && !username.trim().isEmpty() && !username.trim().equals(user.getUsername())) {
            QueryWrapper<User> query = new QueryWrapper<>();
            query.eq("username", username.trim());
            User exist = userMapper.selectOne(query);
            if (exist != null) return "用户名已存在";
            user.setUsername(username.trim());
        }
        if (realName != null && !realName.trim().isEmpty()) {
            user.setRealName(realName.trim());
        }
        if (phone != null && !phone.trim().isEmpty()) {
            // 手机号简单校验：11 位数字
            if (!phone.trim().matches("\\d{11}")) {
                return "手机号必须是11位数字";
            }
            user.setPhone(phone.trim());
        }
        userMapper.updateById(user);
        return "success";
    }

    // ================== 管理员用户管理 ==================

    // 管理员重置某个用户的密码
    public String resetPassword(Long id, String newPassword) {
        if (newPassword == null || newPassword.trim().length() < 6) {
            return "新密码至少6位";
        }
        User user = userMapper.selectById(id);
        if (user == null) return "用户不存在";
        user.setPassword(newPassword.trim());
        userMapper.updateById(user);
        return "success";
    }

    // 全部用户列表
    public List<User> listAll() {
        return userMapper.selectList(null);
    }

    // 管理员新增用户（可指定角色）
    public String addUserByAdmin(User user) {
        if (user.getUsername() == null || user.getUsername().trim().isEmpty()
                || user.getPassword() == null || user.getPassword().trim().isEmpty()
                || user.getRealName() == null || user.getRealName().trim().isEmpty()) {
            return "用户名、密码、真实姓名不能为空";
        }
        if (!Arrays.asList("ADMIN", "DOCTOR", "OWNER").contains(user.getRole())) {
            return "角色必须是 ADMIN、DOCTOR、OWNER 之一";
        }
        if (user.getPassword().trim().length() < 6) {
            return "密码至少6位";
        }
        if (user.getPhone() != null && !user.getPhone().trim().isEmpty()
                && !user.getPhone().trim().matches("\\d{11}")) {
            return "手机号必须是11位数字";
        }
        QueryWrapper<User> query = new QueryWrapper<>();
        query.eq("username", user.getUsername());
        if (userMapper.selectOne(query) != null) {
            return "用户名已存在";
        }
        user.setCreateTime(new Date());
        userMapper.insert(user);
        return "success";
    }

    // 管理员删除用户（不能删除自己）
    public String deleteUser(Long id, Long currentUserId) {
        if (id.equals(currentUserId)) {
            return "不能删除当前登录的账号";
        }
        if (userMapper.selectById(id) == null) {
            return "用户不存在";
        }
        userMapper.deleteById(id);
        return "success";
    }
}
