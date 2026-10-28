package com.pethospital.pet_hospital.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * 预约模块的页面路由（成员B的预约模块，不动 PageController）
 */
@Controller
public class AppointmentPageController {

    // 医生端预约列表页
    @GetMapping("/api/doctor/appointment/page")
    public String toDoctorAppointmentPage() {
        return "doctor/appointment-list";
    }

    // 管理员端预约管理页
    @GetMapping("/api/admin/appointment/page")
    public String toAdminAppointmentPage() {
        return "admin/appointment-list";
    }
}
