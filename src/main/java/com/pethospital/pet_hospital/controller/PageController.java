package com.pethospital.pet_hospital.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller // 注意：这里绝对是 @Controller，没有 Rest！
public class PageController {

    // 访问排班页面
    @GetMapping("/api/doctor/schedule/page")
    public String toSchedulePage() {
        return "doctor/schedule"; 
    }

    // 访问预约页面
    @GetMapping("/api/appointment/page")
    public String toAppointmentPage() {
        return "owner/appointment-add"; 
    }
}