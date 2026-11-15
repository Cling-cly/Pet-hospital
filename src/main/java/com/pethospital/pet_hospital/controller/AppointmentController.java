package com.pethospital.pet_hospital.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.pethospital.pet_hospital.common.Result;
import com.pethospital.pet_hospital.entity.Appointment;
import com.pethospital.pet_hospital.entity.Pet;
import com.pethospital.pet_hospital.entity.User;
import com.pethospital.pet_hospital.mapper.PetMapper;
import com.pethospital.pet_hospital.mapper.UserMapper;
import com.pethospital.pet_hospital.service.AppointmentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpSession;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/appointment")
public class AppointmentController {

    @Autowired
    private AppointmentService appointmentService;

    @Autowired
    private PetMapper petMapper;

    @Autowired
    private UserMapper userMapper;

    // ==================== 登录身份获取（F2：不再造假身份兜底） ====================
    // 未登录或角色不符时返回 null，由各接口自己返回 Result.error("未登录或无权限")
    private Long currentUserId(HttpSession session) {
        return (Long) session.getAttribute("userId");
    }

    private String currentRole(HttpSession session) {
        return (String) session.getAttribute("role");
    }

    // 当前登录的是「宠物主人」时返回他的 id，否则返回 null
    private Long currentOwnerId(HttpSession session) {
        Long uid = currentUserId(session);
        if (uid == null || !"OWNER".equals(currentRole(session))) {
            return null;
        }
        return uid;
    }

    // 当前登录的是「医生」时返回他的 id，否则返回 null
    private Long currentDoctorId(HttpSession session) {
        Long uid = currentUserId(session);
        if (uid == null || !"DOCTOR".equals(currentRole(session))) {
            return null;
        }
        return uid;
    }

    // ==================== 提交预约 ====================
    @PostMapping("/add")
    public Result<?> add(@RequestBody Appointment app, HttpSession session) {
        try {
            Long ownerId = currentOwnerId(session);
            if (ownerId == null) {
                return Result.error("未登录或无权限（请用宠物主人账号登录后预约）");
            }
            app.setOwnerId(ownerId);
            String msg = appointmentService.addAppointment(app);
            if ("success".equals(msg)) {
                Result<String> r = Result.success("预约成功");
                r.setMsg("预约成功，已写入数据库！");
                return r;
            }
            return Result.error(msg);
        } catch (Exception e) {
            // 号源并发冲突等业务异常，把原因直接告诉页面
            return Result.error(e.getMessage());
        }
    }

    // ==================== 取消预约 ====================
    // F3：主人只能取消自己名下的；管理员可取消全部；医生不允许取消
    @GetMapping("/cancel/{id}")
    public Result<?> cancel(@PathVariable Long id, HttpSession session) {
        try {
            Long uid = currentUserId(session);
            String role = currentRole(session);
            if (uid == null) {
                return Result.error("未登录或无权限");
            }
            String msg = appointmentService.cancelAppointment(id, uid, role);
            if ("success".equals(msg)) return Result.success("取消成功");
            return Result.error(msg);
        } catch (Exception e) {
            return Result.error("取消失败，原因：" + e.getMessage());
        }
    }

    // ==================== 改约 ====================
    // 只有待就诊的预约能改约；新排班的号源/停诊/过期都会被校验
    @GetMapping("/reschedule/{id}")
    public Result<?> reschedule(@PathVariable Long id,
                                @RequestParam Long scheduleId,
                                HttpSession session) {
        try {
            Long uid = currentUserId(session);
            String role = currentRole(session);
            if (uid == null) {
                return Result.error("未登录或无权限");
            }
            String msg = appointmentService.rescheduleAppointment(id, scheduleId, uid, role);
            if ("success".equals(msg)) return Result.success("改约成功");
            return Result.error(msg);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // ==================== 我的预约列表 ====================
    @GetMapping("/my")
    public Result<?> my(HttpSession session) {
        try {
            Long ownerId = currentOwnerId(session);
            if (ownerId == null) {
                return Result.error("未登录或无权限（请用宠物主人账号登录）");
            }
            return Result.success(appointmentService.getByOwnerId(ownerId));
        } catch (Exception e) {
            return Result.error("查询失败，原因：" + e.getMessage());
        }
    }

    // ==================== 当前主人名下的宠物（预约页下拉框） ====================
    @GetMapping("/pets")
    public Result<?> pets(HttpSession session) {
        try {
            Long ownerId = currentOwnerId(session);
            if (ownerId == null) {
                return Result.error("未登录或无权限（请用宠物主人账号登录）");
            }
            QueryWrapper<Pet> q = new QueryWrapper<>();
            q.eq("owner_id", ownerId);
            List<Pet> list = petMapper.selectList(q);
            return Result.success(list);
        } catch (Exception e) {
            return Result.error("宠物查询失败，原因：" + e.getMessage());
        }
    }

    // ==================== 可预约的排班（主人预约页 + 改约下拉框） ====================
    // F5⑤：只返回「今天及以后 + 未停诊 + 还有号」的排班
    @GetMapping("/available")
    public Result<?> available() {
        try {
            return Result.success(appointmentService.getAvailableSchedules());
        } catch (Exception e) {
            return Result.error("排班查询失败，原因：" + e.getMessage());
        }
    }

    // ==================== 医生列表（预约页下拉框，不返回密码） ====================
    @GetMapping("/doctors")
    public Result<?> doctors() {
        try {
            QueryWrapper<User> q = new QueryWrapper<>();
            q.select("id", "real_name", "phone").eq("role", "DOCTOR");
            return Result.success(userMapper.selectList(q));
        } catch (Exception e) {
            return Result.error("医生查询失败，原因：" + e.getMessage());
        }
    }

    // ==================== 医生端：当前医生的预约列表 ====================
    @GetMapping("/doctor/list")
    public Result<?> doctorList(HttpSession session) {
        try {
            Long doctorId = currentDoctorId(session);
            if (doctorId == null) {
                return Result.error("未登录或无权限（请用医生账号登录）");
            }
            return Result.success(enrich(appointmentService.getByDoctorId(doctorId)));
        } catch (Exception e) {
            return Result.error("查询失败，原因：" + e.getMessage());
        }
    }

    // ==================== 管理员端：全部预约 + 筛选（F6） ====================
    // 参数都可以不传：status=0待就诊/1已就诊/2已取消/3已过期；startDate/endDate=yyyy-MM-dd；doctorId
    @GetMapping("/all")
    public Result<?> all(@RequestParam(required = false) Integer status,
                         @RequestParam(required = false) String startDate,
                         @RequestParam(required = false) String endDate,
                         @RequestParam(required = false) Long doctorId) {
        try {
            return Result.success(enrich(appointmentService.getAllFiltered(status, startDate, endDate, doctorId)));
        } catch (Exception e) {
            return Result.error("查询失败，原因：" + e.getMessage());
        }
    }

    // ==================== 医生端：标记已就诊 ====================
    // F3：医生只能标记 doctor_id 是自己的预约
    @GetMapping("/complete/{id}")
    public Result<?> complete(@PathVariable Long id, HttpSession session) {
        try {
            Long doctorId = currentDoctorId(session);
            if (doctorId == null) {
                return Result.error("未登录或无权限（请用医生账号登录）");
            }
            String msg = appointmentService.markVisited(id, doctorId);
            if ("success".equals(msg)) return Result.success("已标记为已就诊");
            return Result.error(msg);
        } catch (Exception e) {
            return Result.error("操作失败，原因：" + e.getMessage());
        }
    }

    /**
     * 把预约记录补上宠物名/医生名/主人名，方便页面直接显示。
     */
    private List<Map<String, Object>> enrich(List<Appointment> list) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Appointment a : list) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", a.getId());
            m.put("petId", a.getPetId());
            m.put("doctorId", a.getDoctorId());
            m.put("ownerId", a.getOwnerId());
            m.put("scheduleId", a.getScheduleId());
            Pet p = petMapper.selectById(a.getPetId());
            m.put("petName", p != null && p.getName() != null ? p.getName() : ("宠物" + a.getPetId()));
            User d = userMapper.selectById(a.getDoctorId());
            m.put("doctorName", d != null && d.getRealName() != null ? d.getRealName() : ("医生" + a.getDoctorId()));
            User o = userMapper.selectById(a.getOwnerId());
            m.put("ownerName", o != null && o.getRealName() != null ? o.getRealName() : ("主人" + a.getOwnerId()));
            m.put("appointmentDate", a.getAppointmentDate());
            m.put("timeSlot", a.getTimeSlot());
            m.put("status", a.getStatus());
            m.put("remark", a.getRemark());
            out.add(m);
        }
        return out;
    }
}
