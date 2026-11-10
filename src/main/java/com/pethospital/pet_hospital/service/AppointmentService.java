package com.pethospital.pet_hospital.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.pethospital.pet_hospital.entity.Appointment;
import com.pethospital.pet_hospital.entity.DoctorSchedule;
import com.pethospital.pet_hospital.mapper.AppointmentMapper;
import com.pethospital.pet_hospital.mapper.DoctorScheduleMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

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
        // 注意：LocalDate 直接传给 SQL Server 驱动会被当作 varbinary，
        // 与 date 列比较报"数据类型不兼容"，所以转成 yyyy-MM-dd 字符串让数据库自动转换
        QueryWrapper<Appointment> query = new QueryWrapper<>();
        query.eq("doctor_id", app.getDoctorId())
             .eq("appointment_date", app.getAppointmentDate().toString())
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

    // 按宠物主人查询他名下的所有预约（给页面列表用）
    public List<Appointment> getByOwnerId(Long ownerId) {
        QueryWrapper<Appointment> query = new QueryWrapper<>();
        query.eq("owner_id", ownerId).orderByDesc("id");
        return appointmentMapper.selectList(query);
    }

    // 按医生查询他的预约列表（医生端用）
    public List<Appointment> getByDoctorId(Long doctorId) {
        QueryWrapper<Appointment> query = new QueryWrapper<>();
        query.eq("doctor_id", doctorId).orderByDesc("id");
        return appointmentMapper.selectList(query);
    }

    // 查询全部预约（管理员端用）
    public List<Appointment> getAll() {
        QueryWrapper<Appointment> query = new QueryWrapper<>();
        query.orderByDesc("id");
        return appointmentMapper.selectList(query);
    }

    // 标记已就诊：status 0(待就诊) -> 1(已就诊)
    public String markVisited(Long id) {
        Appointment app = appointmentMapper.selectById(id);
        if (app == null) {
            return "预约记录不存在";
        }
        if (app.getStatus() != 0) {
            return "只有「待就诊」的预约才能标记为已就诊";
        }
        app.setStatus(1);
        appointmentMapper.updateById(app);
        return "success";
    }
}