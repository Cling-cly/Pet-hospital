package com.pethospital.pet_hospital.controller;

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

    // 新增排班：加了 try-catch，失败时把真实错误原因返回给页面弹窗
    @PostMapping("/add")
    public Result<?> add(@RequestBody DoctorSchedule schedule, HttpSession session) {
        try {
            Long doctorId = (Long) session.getAttribute("userId");
            schedule.setDoctorId(doctorId != null ? doctorId : 1L);
            schedule.setBookedNum(0);
            schedule.setStatus(1);
            schedule.setCreateTime(LocalDateTime.now());
            scheduleMapper.insert(schedule);

            Result<String> r = Result.success("排班成功");
            r.setMsg("排班成功，已写入数据库！");
            return r;
        } catch (Exception e) {
            // 关键：把数据库真实报错返回到前端弹窗，方便排查
            return Result.error("写入失败，原因：" + e.getMessage());
        }
    }

    // 排班列表：页面用它显示数据库里已有的排班
    @GetMapping("/list")
    public Result<?> list() {
        try {
            List<DoctorSchedule> list = scheduleMapper.selectList(null);
            return Result.success(list);
        } catch (Exception e) {
            return Result.error("查询失败，原因：" + e.getMessage());
        }
    }
}
