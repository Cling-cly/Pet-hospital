package com.pethospital.pet_hospital.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller // 页面跳转用 @Controller，返回模板名
public class PageController {

    //根路径：按角色跳转到对应首页，没登录去登录页
    @GetMapping("/")
    public String index(HttpServletRequest request) {
        Object role = request.getSession().getAttribute("role");
        if ("ADMIN".equals(role)) return "redirect:/admin/home";
        if ("DOCTOR".equals(role)) return "redirect:/doctor/home";
        if ("OWNER".equals(role)) return "redirect:/owner/home";
        return "redirect:/login";
    }

    // ================== 公共页面 ==================

    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    @GetMapping("/register")
    public String registerPage() {
        return "register";
    }

    @GetMapping("/forgot-password")
    public String forgotPasswordPage() {
        return "forgot-password";
    }

    // ================== 宠物主人页面 ==================

    @GetMapping("/owner/home")
    public String ownerHome() {
        return "owner/home";
    }

    @GetMapping("/owner/pet-list")
    public String ownerPetList() {
        return "owner/pet-list";
    }

    // 个人中心（通用页面）
    @GetMapping("/owner/profile")
    public String ownerProfile() {
        return "owner/profile";
    }

    // ================== 医生页面 ==================

    @GetMapping("/doctor/home")
    public String doctorHome() {
        return "doctor/home";
    }

    // ================== 管理员页面 ==================

    @GetMapping("/admin/home")
    public String adminHome() {
        return "admin/home";
    }

    @GetMapping("/admin/user-list")
    public String adminUserList() {
        return "admin/user-list";
    }

    // 访问排班页面（医生）
    @GetMapping("/api/doctor/schedule/page")
    public String toSchedulePage() {
        return "doctor/schedule";
    }

    // 访问预约页面（宠物主人）
    @GetMapping("/api/appointment/page")
    public String toAppointmentPage() {
        return "owner/appointment-add";
    }
}
