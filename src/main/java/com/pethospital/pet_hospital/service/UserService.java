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

    // ================== 管理员用户管理 ==================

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
