package com.pethospital.pet_hospital.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.pethospital.pet_hospital.common.Result;
import com.pethospital.pet_hospital.entity.DoctorSchedule;
import com.pethospital.pet_hospital.mapper.DoctorScheduleMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpSession;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/doctor/schedule")
public class DoctorScheduleController {

    @Autowired
    private DoctorScheduleMapper scheduleMapper;

    @PostMapping("/add")
    public Result<?> add(@RequestBody DoctorSchedule schedule, HttpSession session) {
        Long doctorId = (Long) session.getAttribute("userId");
        schedule.setDoctorId(doctorId);
        schedule.setBookedNum(0); 
        schedule.setStatus(1);    
        schedule.setCreateTime(LocalDateTime.now());
        scheduleMapper.insert(schedule);
        return Result.success("排班成功");
    }

    @GetMapping("/list")
    public Result<?> list(HttpSession session) {
        Long doctorId = (Long) session.getAttribute("userId");
        List<DoctorSchedule> list = scheduleMapper.selectList(
            new QueryWrapper<DoctorSchedule>().eq("doctor_id", doctorId)
        );
        return Result.success(list);
    }
}