package com.pethospital.pet_hospital.controller;

import com.pethospital.pet_hospital.common.Result;
import com.pethospital.pet_hospital.entity.Appointment;
import com.pethospital.pet_hospital.entity.MedicalRecord;
import com.pethospital.pet_hospital.entity.MedicalRecordVO;
import com.pethospital.pet_hospital.entity.MedicalStatisticsVO;
import com.pethospital.pet_hospital.mapper.AppointmentMapper;
import com.pethospital.pet_hospital.mapper.MedicalRecordMapper;
import com.pethospital.pet_hospital.service.MedicalRecordService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Controller
public class MedicalRecordController {

    @Autowired
    private MedicalRecordService medicalRecordService;
    @Autowired
    private MedicalRecordMapper medicalRecordMapper;
    @Autowired
    private AppointmentMapper appointmentMapper;

    // ================== 1. 页面跳转 ==================

    // L6: 管理员查看全部
    @GetMapping("/admin/medicalRecord/list")
    public String adminList(@RequestParam(required = false) String keyword,
                            @RequestParam(required = false) Integer archiveStatus,
                            Model model, HttpSession session) {
        String role = (String) session.getAttribute("role");
        if (!"ADMIN".equals(role)) {
            return "redirect:/login";
        }
        List<MedicalRecordVO> list = medicalRecordMapper.selectRecordList(null, null, keyword, archiveStatus);
        model.addAttribute("recordList", list);
        model.addAttribute("keyword", keyword);
        model.addAttribute("archiveStatus", archiveStatus);
        return "admin/medical-record-list";
    }

    // L6: 医生查看自己
    @GetMapping("/doctor/medicalRecord/list")
    public String doctorList(@RequestParam(required = false) String keyword,
                             @RequestParam(required = false) Integer archiveStatus,
                             Model model, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        String role = (String) session.getAttribute("role");
        if (userId == null || !"DOCTOR".equals(role)) {
            return "redirect:/login";
        }
        List<MedicalRecordVO> list = medicalRecordMapper.selectRecordList(userId, null, keyword, archiveStatus);
        model.addAttribute("recordList", list);
        model.addAttribute("keyword", keyword);
        model.addAttribute("archiveStatus", archiveStatus);
        return "doctor/medical-record-list";
    }

    // ============ 病历详情（按角色鉴权） ============

    // 管理员查看任意病历详情
    @GetMapping("/admin/medicalRecord/detail/{id}")
    public String adminDetail(@PathVariable Long id, Model model, HttpSession session) {
        String role = (String) session.getAttribute("role");
        if (!"ADMIN".equals(role)) return "redirect:/login";
        MedicalRecordVO record = medicalRecordMapper.selectRecordDetail(id, null, null);
        if (record == null) return "redirect:/admin/medicalRecord/list";
        model.addAttribute("record", record);
        model.addAttribute("backUrl", "/admin/medicalRecord/list");
        return "medical-record-detail";
    }

    // 医生查看自己病历详情（强制 doctor_id = 当前医生）
    @GetMapping("/doctor/medicalRecord/detail/{id}")
    public String doctorDetail(@PathVariable Long id, Model model, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        String role = (String) session.getAttribute("role");
        if (userId == null || !"DOCTOR".equals(role)) return "redirect:/login";
        MedicalRecordVO record = medicalRecordMapper.selectRecordDetail(id, userId, null);
        if (record == null) return "redirect:/doctor/medicalRecord/list";
        model.addAttribute("record", record);
        model.addAttribute("backUrl", "/doctor/medicalRecord/list");
        return "medical-record-detail";
    }

    // 宠物主人查看自己宠物病历详情（强制 owner_id = 当前主人）
    @GetMapping("/owner/medicalRecord/detail/{id}")
    public String ownerDetail(@PathVariable Long id, Model model, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        String role = (String) session.getAttribute("role");
        if (userId == null || !"OWNER".equals(role)) return "redirect:/login";
        MedicalRecordVO record = medicalRecordMapper.selectRecordDetail(id, null, userId);
        if (record == null) return "redirect:/owner/medicalRecord/list";
        model.addAttribute("record", record);
        model.addAttribute("backUrl", "/owner/medicalRecord/list");
        return "medical-record-detail";
    }

    // ============ 管理员统计（技术规范 10.(4)） ============

    // 统计页面
    @GetMapping("/admin/medicalRecord/stats")
    public String statsPage(Model model, HttpSession session) {
        String role = (String) session.getAttribute("role");
        if (!"ADMIN".equals(role)) return "redirect:/login";
        model.addAttribute("stats", medicalRecordService.getStatistics());
        return "admin/medical-record-stats";
    }

    // 统计 JSON 接口（统一 Result<T> 格式）
    @GetMapping("/api/medicalRecord/stats")
    @ResponseBody
    public Result<MedicalStatisticsVO> statsApi(HttpSession session) {
        String role = (String) session.getAttribute("role");
        if (!"ADMIN".equals(role)) return Result.error("无权限");
        return Result.success(medicalRecordService.getStatistics());
    }

    // ============ 录入 / 编辑 共用页面 ============

    /**
     * 病历录入页。两种进入方式：
     * 1) 普通进入：无appointmentId，展示可写病历的预约下拉框；
     * 2) P0-2 一键进病历：带 appointmentId，后端按预约ID查出 petId/ownerId/appointmentId
     *    自动填进表单（隐藏 ID 输入框），无需医生再手选。
     */
    @GetMapping("/doctor/medicalRecord/add")
    public String addPage(@RequestParam(required = false) Long appointmentId,
                          Model model, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        String role = (String) session.getAttribute("role");
        if (userId == null || !"DOCTOR".equals(role)) {
            return "redirect:/login";
        }

        if (appointmentId != null) {
            Appointment appt = appointmentMapper.selectById(appointmentId);
            // 必须是本人、已就诊、且尚未写过病历的预约
            Long exist = medicalRecordService.count(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<MedicalRecord>()
                    .eq(MedicalRecord::getAppointmentId, appointmentId)
                    .eq(MedicalRecord::getDeleted, 0));
            if (appt == null || appt.getStatus() != 1 || !userId.equals(appt.getDoctorId()) || exist > 0) {
                return "redirect:/api/doctor/appointment/page";
            }
            MedicalRecordVO preset = new MedicalRecordVO();
            preset.setId(appt.getId());            // appointmentId
            preset.setPetId(appt.getPetId());      // petId
            preset.setOwnerId(appt.getOwnerId());  // ownerId
            model.addAttribute("preset", preset);
        } else {
            List<MedicalRecordVO> apptList = medicalRecordMapper.selectAvailableAppointments(userId);
            model.addAttribute("apptList", apptList);
        }
        return "doctor/medical-record-add";
    }

    // L6: 宠物主人查看
    @GetMapping("/owner/medicalRecord/list")
    public String ownerList(Model model, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        String role = (String) session.getAttribute("role");
        if (userId == null || !"OWNER".equals(role)) {
            return "redirect:/login";
        }
        List<MedicalRecordVO> list = medicalRecordMapper.selectRecordList(null, userId, null, null);
        model.addAttribute("recordList", list);
        return "owner/medical-record-list";
    }

    // P0-1: 编辑页复用录入页布局（返回同一个模板，带 record 即为编辑模式）
    @GetMapping("/doctor/medicalRecord/edit/{id}")
    public String editPage(@PathVariable Long id, Model model, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        String role = (String) session.getAttribute("role");
        if (userId == null || !"DOCTOR".equals(role)) return "redirect:/login";

        MedicalRecord record = medicalRecordService.getById(id);
        if (record == null) return "redirect:/doctor/medicalRecord/list";
        if (Integer.valueOf(0).equals(record.getArchiveStatus()) && record.getDoctorId().equals(userId)) {
            model.addAttribute("record", record);
            return "doctor/medical-record-add";
        }
        return "redirect:/doctor/medicalRecord/list";
    }

    // ================== 2. API 接口 ==================

    // L1 & L2 & L3 & R4 & R5: 录入病历
    // P0-2: petId/ownerId 由隐藏框带回，但后端仍以 appointmentId 重新查库赋值，防止篡改
    @PostMapping("/api/medicalRecord/add")
    public String addApi(@RequestParam Long appointmentId,
                         @RequestParam(required = false) Long petId,
                         @RequestParam(required = false) Long ownerId,
                         @RequestParam String symptoms,
                         @RequestParam String diagnosis,
                         @RequestParam(required = false) String treatment,
                         @RequestParam(required = false) String prescription,
                         @RequestParam(required = false) String remark,
                         @RequestParam(required = false, defaultValue = "TREATED") String consultType,
                         HttpSession session, Model model) {
        Long userId = (Long) session.getAttribute("userId");
        String role = (String) session.getAttribute("role");
        if (userId == null || !"DOCTOR".equals(role)) return "redirect:/login"; // R4

        try {
            if (diagnosis == null || diagnosis.trim().isEmpty()) {
                throw new RuntimeException("诊断不能为空！");
            }
            // 【修复R5：后端校验防止重复提交】
            Long existCount = medicalRecordService.count(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<MedicalRecord>()
                    .eq(MedicalRecord::getAppointmentId, appointmentId)
                    .eq(MedicalRecord::getDeleted, 0)
            );
            if (existCount > 0) throw new RuntimeException("该预约已录入病历，请勿重复提交！");

            Appointment appt = appointmentMapper.selectById(appointmentId);
            if (appt == null || appt.getStatus() != 1) throw new RuntimeException("预约不存在或未就诊！");
            if (!appt.getDoctorId().equals(userId)) throw new RuntimeException("越权：这不是你的接诊记录！");

            MedicalRecord record = new MedicalRecord();
            record.setAppointmentId(appt.getId());
            record.setPetId(appt.getPetId());
            record.setOwnerId(appt.getOwnerId());
            record.setDoctorId(userId);
            record.setSymptoms(symptoms);
            record.setDiagnosis(diagnosis.trim());
            record.setTreatment(treatment);
            record.setPrescription(prescription);
            record.setRemark(remark);
            record.setConsultType(consultType == null || consultType.trim().isEmpty()
                    ? "TREATED" : consultType.trim());
            record.setVisitTime(LocalDateTime.now());
            record.setArchiveStatus(0);
            record.setCreateTime(LocalDateTime.now());
            record.setDeleted(0);

            // L9: 病历号 = P{petId}-{yyyyMMdd}-{当日序号}（仅作显示，主键 id 保持自增不变）
            // 日期优先用就诊预约的 appointmentDate（Appointment 现有字段，不依赖其他人改动），为空取今天
            LocalDate visitDate = appt.getAppointmentDate() != null ? appt.getAppointmentDate() : LocalDate.now();
            String dateStr = visitDate.format(DateTimeFormatter.BASIC_ISO_DATE); // 20261121
            String prefix = "P" + appt.getPetId() + "-" + dateStr + "-";
            // 当日序号按"宠物 + 日期"计数（统计所有行，含软删病历，避免与唯一索引冲突），不是全局计数
            Long todayCount = medicalRecordService.count(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<MedicalRecord>()
                    .likeRight(MedicalRecord::getRecordNo, prefix));
            record.setRecordNo(String.format("%s%02d", prefix, todayCount + 1));

            medicalRecordService.save(record);
        } catch (Exception e) {
            // 修复405：不能用 forward 转发到只有 @GetMapping 的录入页（forward 会保留 POST 方法导致 405），
            // 改为直接渲染模板显示友好提示，并回显已填内容、重建预约下拉框。
            model.addAttribute("errorMsg", e.getMessage());
            MedicalRecord form = new MedicalRecord();
            form.setSymptoms(symptoms);
            form.setDiagnosis(diagnosis);
            form.setConsultType(consultType);
            form.setTreatment(treatment);
            form.setPrescription(prescription);
            form.setRemark(remark);
            model.addAttribute("form", form);
            model.addAttribute("apptList", medicalRecordMapper.selectAvailableAppointments(userId));
            return "doctor/medical-record-add";
        }
        return "redirect:/doctor/medicalRecord/list";
    }

    // P0-1: 修改病历 —— 调用 service 方法，规则由 service 统一校验（未归档 + 医生只能改自己的）
    @PostMapping("/api/medicalRecord/update")
    public String updateApi(MedicalRecord form, HttpSession session, Model model) {
        Long userId = (Long) session.getAttribute("userId");
        String role = (String) session.getAttribute("role");
        if (userId == null || !"DOCTOR".equals(role)) return "redirect:/login";

        boolean ok = medicalRecordService.updateRecord(form, userId);
        if (!ok) {
            model.addAttribute("errorMsg", "修改失败：病历不存在、已归档，或不是你的病历");
            model.addAttribute("record", medicalRecordService.getById(form.getId()));
            return "doctor/medical-record-add";
        }
        return "redirect:/doctor/medicalRecord/list";
    }

    // 【修复R3：越权删除漏洞】
    @GetMapping("/api/medicalRecord/delete/{id}")
    public String deleteApi(@PathVariable Long id, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        String role = (String) session.getAttribute("role");
        if (userId == null) return "redirect:/login";

        // 修复：删除后按角色跳回各自的病历列表，避免管理员被跳到医生列表后遭拦截器踢回首页
        String backToList = medicalRecordListPath(role);
        MedicalRecord record = medicalRecordService.getById(id);

        // 校验：已归档不可删 + 越权拦截（不满足条件时静默跳回原列表）
        if (record != null && Integer.valueOf(0).equals(record.getArchiveStatus())) {
            if ("ADMIN".equals(role) || ("DOCTOR".equals(role) && record.getDoctorId().equals(userId))) {
                record.setDeleted(1);
                medicalRecordService.updateById(record);
            }
        }
        return "redirect:" + backToList;
    }

    /** 按角色返回对应的病历列表路径（页面跳转统一入口，避免跨角色跳转被拦截器重定向） */
    private String medicalRecordListPath(String role) {
        if ("ADMIN".equals(role)) return "/admin/medicalRecord/list";
        if ("DOCTOR".equals(role)) return "/doctor/medicalRecord/list";
        return "/owner/medicalRecord/list";
    }

    // L5: 归档
    @GetMapping("/api/medicalRecord/archive/{id}")
    public String archiveApi(@PathVariable Long id, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        String role = (String) session.getAttribute("role");
        if (userId == null) return "redirect:/login";

        medicalRecordService.archiveRecord(id, userId, role);
        if ("ADMIN".equals(role)) return "redirect:/admin/medicalRecord/list";
        return "redirect:/doctor/medicalRecord/list";
    }

    // L5: 撤销归档（仅管理员）
    @GetMapping("/api/medicalRecord/unarchive/{id}")
    public String unarchiveApi(@PathVariable Long id, HttpSession session) {
        String role = (String) session.getAttribute("role");
        if ("ADMIN".equals(role)) {
            MedicalRecord record = medicalRecordService.getById(id);
            if (record != null) {
                record.setArchiveStatus(0);
                record.setArchiveTime(null);
                medicalRecordService.updateById(record);
            }
            return "redirect:/admin/medicalRecord/list";
        }
        return "redirect:/login";
    }
}
