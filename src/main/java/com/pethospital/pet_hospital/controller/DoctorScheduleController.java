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

/**
 * 医生排班管理（成员B）
 * 注意：/api/doctor/** 已被拦截器限定为 DOCTOR 角色；
 * 但 /api/doctor/schedule/list 在拦截器里是「只要求登录」的例外路径（主人预约页要用），
 * 所以医生端自己的列表用 /mine，主人可约排班用 /api/appointment/available。
 */
@RestController
@RequestMapping("/api/doctor/schedule")
public class DoctorScheduleController {

    @Autowired
    private DoctorScheduleMapper scheduleMapper;

    // 当前登录医生 id（拦截器已保证是 DOCTOR，这里再兜底判断一次）
    private Long currentDoctorId(HttpSession session) {
        Long uid = (Long) session.getAttribute("userId");
        if (uid == null || !"DOCTOR".equals(session.getAttribute("role"))) {
            return null;
        }
        return uid;
    }

    // ==================== 新增排班 ====================
    @PostMapping("/add")
    public Result<?> add(@RequestBody DoctorSchedule schedule, HttpSession session) {
        try {
            Long doctorId = currentDoctorId(session);
            if (doctorId == null) {
                return Result.error("未登录或无权限（请用医生账号登录）");
            }
            if (schedule.getScheduleDate() == null || schedule.getTimeSlot() == null
                    || schedule.getTotalNum() == null || schedule.getTotalNum() <= 0) {
                return Result.error("日期、时间段、总人数都不能为空，且总人数必须大于 0");
            }
            // 时间段规范提示：统一用英文冒号
            if (schedule.getTimeSlot().contains("：")) {
                return Result.error("时间段请用英文冒号，例如 09:00-10:00");
            }

            // 同一医生同一天同一时段只能有一条排班（数据库也有唯一约束，这里先给友好提示）
            QueryWrapper<DoctorSchedule> dup = new QueryWrapper<>();
            dup.eq("doctor_id", doctorId)
               .eq("schedule_date", schedule.getScheduleDate().toString())
               .eq("time_slot", schedule.getTimeSlot());
            if (scheduleMapper.selectCount(dup) > 0) {
                return Result.error("该日期的这个时段已有排班，不能重复添加");
            }

            schedule.setDoctorId(doctorId);
            schedule.setBookedNum(0);
            schedule.setStatus(1);
            schedule.setCreateTime(LocalDateTime.now());
            scheduleMapper.insert(schedule);

            Result<String> r = Result.success("排班成功");
            r.setMsg("排班成功，已写入数据库！");
            return r;
        } catch (Exception e) {
            return Result.error("写入失败，原因：" + e.getMessage());
        }
    }

    // ==================== 医生端：只看自己的排班（F5①） ====================
    @GetMapping("/mine")
    public Result<?> mine(HttpSession session) {
        try {
            Long doctorId = currentDoctorId(session);
            if (doctorId == null) {
                return Result.error("未登录或无权限（请用医生账号登录）");
            }
            QueryWrapper<DoctorSchedule> q = new QueryWrapper<>();
            q.eq("doctor_id", doctorId)
             .orderByDesc("schedule_date")
             .orderByAsc("time_slot");
            List<DoctorSchedule> list = scheduleMapper.selectList(q);
            return Result.success(list);
        } catch (Exception e) {
            return Result.error("查询失败，原因：" + e.getMessage());
        }
    }

    // ==================== 排班列表（公开查询，主人预约页也用它做兼容保留） ====================
    @GetMapping("/list")
    public Result<?> list() {
        try {
            List<DoctorSchedule> list = scheduleMapper.selectList(null);
            return Result.success(list);
        } catch (Exception e) {
            return Result.error("查询失败，原因：" + e.getMessage());
        }
    }

    // ==================== 停诊 / 复诊（F5②，改 status 字段，不删数据） ====================
    // status=0 停诊；status=1 复诊。只能操作自己的排班
    @PostMapping("/status/{id}")
    public Result<?> changeStatus(@PathVariable Long id,
                                  @RequestParam Integer status,
                                  HttpSession session) {
        try {
            Long doctorId = currentDoctorId(session);
            if (doctorId == null) {
                return Result.error("未登录或无权限（请用医生账号登录）");
            }
            if (status == null || (status != 0 && status != 1)) {
                return Result.error("status 只能是 0（停诊）或 1（复诊）");
            }
            DoctorSchedule schedule = scheduleMapper.selectById(id);
            if (schedule == null) {
                return Result.error("排班记录不存在");
            }
            if (!doctorId.equals(schedule.getDoctorId())) {
                return Result.error("只能操作自己的排班");
            }
            schedule.setStatus(status);
            schedule.setUpdateTime(LocalDateTime.now());
            scheduleMapper.updateById(schedule);
            return Result.success(status == 0 ? "已停诊" : "已复诊");
        } catch (Exception e) {
            return Result.error("操作失败，原因：" + e.getMessage());
        }
    }

    // ==================== 修改总号源（F5③，不能小于已预约数） ====================
    @PostMapping("/total/{id}")
    public Result<?> changeTotal(@PathVariable Long id,
                                 @RequestParam Integer totalNum,
                                 HttpSession session) {
        try {
            Long doctorId = currentDoctorId(session);
            if (doctorId == null) {
                return Result.error("未登录或无权限（请用医生账号登录）");
            }
            if (totalNum == null || totalNum <= 0) {
                return Result.error("总人数必须大于 0");
            }
            DoctorSchedule schedule = scheduleMapper.selectById(id);
            if (schedule == null) {
                return Result.error("排班记录不存在");
            }
            if (!doctorId.equals(schedule.getDoctorId())) {
                return Result.error("只能操作自己的排班");
            }
            if (totalNum < schedule.getBookedNum()) {
                return Result.error("总号源不能小于已预约数（已预约 " + schedule.getBookedNum() + " 人）");
            }
            schedule.setTotalNum(totalNum);
            schedule.setUpdateTime(LocalDateTime.now());
            scheduleMapper.updateById(schedule);
            return Result.success("号源已改为 " + totalNum);
        } catch (Exception e) {
            return Result.error("操作失败，原因：" + e.getMessage());
        }
    }

    // ==================== 删除排班（F5④，已有预约的不允许删） ====================
    // 已有人预约 → 拒绝删除，提示用「停诊」；没人才允许真删
    @PostMapping("/delete/{id}")
    public Result<?> delete(@PathVariable Long id, HttpSession session) {
        try {
            Long doctorId = currentDoctorId(session);
            if (doctorId == null) {
                return Result.error("未登录或无权限（请用医生账号登录）");
            }
            DoctorSchedule schedule = scheduleMapper.selectById(id);
            if (schedule == null) {
                return Result.error("排班记录不存在");
            }
            if (!doctorId.equals(schedule.getDoctorId())) {
                return Result.error("只能操作自己的排班");
            }
            if (schedule.getBookedNum() != null && schedule.getBookedNum() > 0) {
                return Result.error("该排班已有 " + schedule.getBookedNum()
                        + " 人预约，不能删除，请使用「停诊」");
            }
            scheduleMapper.deleteById(id);
            return Result.success("排班已删除");
        } catch (Exception e) {
            return Result.error("删除失败，原因：" + e.getMessage());
        }
    }
}
