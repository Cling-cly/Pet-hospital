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

    /**
     * 测试阶段取"当前宠物主人"的 id：
     * 如果没登录、或登录的不是宠物主人（比如登了医生），统一当成 owner1(id=2)，
     * 避免因为登录态问题导致查不到宠物。
     */
    private Long resolveOwnerId(HttpSession session) {
        Long uid = (Long) session.getAttribute("userId");
        if (uid == null) return 2L;
        User u = userMapper.selectById(uid);
        if (u == null || !"OWNER".equals(u.getRole())) return 2L;
        return uid;
    }

    // 提交预约
    @PostMapping("/add")
    public Result<?> add(@RequestBody Appointment app, HttpSession session) {
        try {
            app.setOwnerId(resolveOwnerId(session));
            String msg = appointmentService.addAppointment(app);
            if ("success".equals(msg)) {
                Result<String> r = Result.success("预约成功");
                r.setMsg("预约成功，已写入数据库！");
                return r;
            }
            return Result.error(msg);
        } catch (Exception e) {
            return Result.error("预约失败，原因：" + e.getMessage());
        }
    }

    // 取消预约
    @GetMapping("/cancel/{id}")
    public Result<?> cancel(@PathVariable Long id) {
        try {
            String msg = appointmentService.cancelAppointment(id);
            if ("success".equals(msg)) return Result.success("取消成功");
            return Result.error(msg);
        } catch (Exception e) {
            return Result.error("取消失败，原因：" + e.getMessage());
        }
    }

    // 我的预约列表
    @GetMapping("/my")
    public Result<?> my(HttpSession session) {
        try {
            return Result.success(appointmentService.getByOwnerId(resolveOwnerId(session)));
        } catch (Exception e) {
            return Result.error("查询失败，原因：" + e.getMessage());
        }
    }

    // 当前主人名下的宠物（给预约页下拉框用）
    @GetMapping("/pets")
    public Result<?> pets(HttpSession session) {
        try {
            QueryWrapper<Pet> q = new QueryWrapper<>();
            q.eq("owner_id", resolveOwnerId(session));
            List<Pet> list = petMapper.selectList(q);
            return Result.success(list);
        } catch (Exception e) {
            return Result.error("宠物查询失败，原因：" + e.getMessage());
        }
    }

    // 医生列表（给预约页下拉框用，不返回密码）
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

    // 医生端：当前医生的预约列表
    @GetMapping("/doctor/list")
    public Result<?> doctorList(HttpSession session) {
        try {
            return Result.success(enrich(appointmentService.getByDoctorId(resolveDoctorId(session))));
        } catch (Exception e) {
            return Result.error("查询失败，原因：" + e.getMessage());
        }
    }

    // 管理员端：全部预约
    @GetMapping("/all")
    public Result<?> all() {
        try {
            return Result.success(enrich(appointmentService.getAll()));
        } catch (Exception e) {
            return Result.error("查询失败，原因：" + e.getMessage());
        }
    }

    // 医生端：把预约标记为已就诊
    @GetMapping("/complete/{id}")
    public Result<?> complete(@PathVariable Long id) {
        try {
            String msg = appointmentService.markVisited(id);
            if ("success".equals(msg)) return Result.success("已标记为已就诊");
            return Result.error(msg);
        } catch (Exception e) {
            return Result.error("操作失败，原因：" + e.getMessage());
        }
    }

    /**
     * 测试阶段取"当前医生"的 id：没登录或登录的不是医生，就当成 doc1(id=1)。
     */
    private Long resolveDoctorId(HttpSession session) {
        Long uid = (Long) session.getAttribute("userId");
        if (uid == null) return 1L;
        User u = userMapper.selectById(uid);
        if (u == null || !"DOCTOR".equals(u.getRole())) return 1L;
        return uid;
    }

    /**
     * 把预约记录补上宠物名/医生名/主人名，方便页面直接显示。
     */
    private List<Map<String, Object>> enrich(List<Appointment> list) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Appointment a : list) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", a.getId());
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
