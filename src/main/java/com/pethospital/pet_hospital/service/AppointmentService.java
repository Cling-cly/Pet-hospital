package com.pethospital.pet_hospital.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.pethospital.pet_hospital.entity.Appointment;
import com.pethospital.pet_hospital.entity.DoctorSchedule;
import com.pethospital.pet_hospital.mapper.AppointmentMapper;
import com.pethospital.pet_hospital.mapper.DoctorScheduleMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class AppointmentService {

    @Autowired
    private AppointmentMapper appointmentMapper;

    @Autowired
    private DoctorScheduleMapper scheduleMapper;

    // 提交预约
    public String addAppointment(Appointment app) {
        DoctorSchedule schedule = scheduleMapper.selectById(app.getScheduleId());
        if (schedule == null || schedule.getStatus() == 0) {
            return "排班不存在或已停诊";
        }
        if (schedule.getBookedNum() >= schedule.getTotalNum()) {
            return "号源已满";
        }

        // 冲突检测
        QueryWrapper<Appointment> query = new QueryWrapper<>();
        query.eq("doctor_id", app.getDoctorId())
             .eq("appointment_date", app.getAppointmentDate())
             .eq("time_slot", app.getTimeSlot())
             .eq("pet_id", app.getPetId())
             .ne("status", 2);
        if (appointmentMapper.selectCount(query) > 0) {
            return "该宠物在此时段已预约过，请勿重复提交";
        }

        app.setStatus(0);
        app.setCreateTime(LocalDateTime.now());
        appointmentMapper.insert(app);

        schedule.setBookedNum(schedule.getBookedNum() + 1);
        scheduleMapper.updateById(schedule);

        return "success";
    }

    // 取消预约
    public String cancelAppointment(Long id) {
        Appointment app = appointmentMapper.selectById(id);
        if (app == null || app.getStatus() != 0) {
            return "只能取消待就诊的预约";
        }
        app.setStatus(2);
        appointmentMapper.updateById(app);

        DoctorSchedule schedule = scheduleMapper.selectById(app.getScheduleId());
        if (schedule != null && schedule.getBookedNum() > 0) {
            schedule.setBookedNum(schedule.getBookedNum() - 1);
            scheduleMapper.updateById(schedule);
        }
        return "success";
    }
}