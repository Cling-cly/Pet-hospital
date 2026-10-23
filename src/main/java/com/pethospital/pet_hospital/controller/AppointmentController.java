package com.pethospital.pet_hospital.controller;

import com.pethospital.pet_hospital.common.Result;
import com.pethospital.pet_hospital.entity.Appointment;
import com.pethospital.pet_hospital.service.AppointmentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpSession;

@RestController
@RequestMapping("/api/appointment")
public class AppointmentController {

    @Autowired
    private AppointmentService appointmentService;

    @PostMapping("/add")
    public Result<?> add(@RequestBody Appointment app, HttpSession session) {
        Long ownerId = (Long) session.getAttribute("userId");
        app.setOwnerId(ownerId); 
        String msg = appointmentService.addAppointment(app);
        if ("success".equals(msg)) {
            return Result.success("预约成功");
        }
        return Result.error(msg);
    }

    @GetMapping("/cancel/{id}")
    public Result<?> cancel(@PathVariable Long id) {
        String msg = appointmentService.cancelAppointment(id);
        if ("success".equals(msg)) {
            return Result.success("取消成功");
        }
        return Result.error(msg);
    }
}