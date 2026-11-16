package com.pethospital.pet_hospital.controller;

import com.pethospital.pet_hospital.entity.Appointment;
import com.pethospital.pet_hospital.entity.MedicalRecord;
import com.pethospital.pet_hospital.entity.MedicalRecordVO;
import com.pethospital.pet_hospital.mapper.AppointmentMapper;
import com.pethospital.pet_hospital.mapper.MedicalRecordMapper;
import com.pethospital.pet_hospital.service.MedicalRecordService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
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

    // L1: 医生录入页（带下拉框）【修复R4：去掉假身份兜底】
    @GetMapping("/doctor/medicalRecord/add")
    public String addPage(Model model, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        String role = (String) session.getAttribute("role");
        
        if (userId == null || !"DOCTOR".equals(role)) {
            return "redirect:/login";
        }
        
        List<MedicalRecordVO> apptList = medicalRecordMapper.selectAvailableAppointments(userId);
        model.addAttribute("apptList", apptList);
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

    // 【修复R1：新增编辑页面跳转】
    @GetMapping("/doctor/medicalRecord/edit/{id}")
    public String editPage(@PathVariable Long id, Model model, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        String role = (String) session.getAttribute("role");
        if (userId == null) return "redirect:/login";

        MedicalRecord record = medicalRecordService.getById(id);
        if (record == null) {
            return "redirect:/doctor/medicalRecord/list";
        }
        
        // 校验：只能改自己的，且未归档
        if (record.getArchiveStatus() == 0 && record.getDoctorId().equals(userId)) {
            model.addAttribute("record", record);
            return "doctor/medical-record-edit"; 
        } else {
            return "redirect:/doctor/medicalRecord/list";
        }
    }

    // ================== 2. API 接口 ==================

    // L1 & L2 & L3 & R4 & R5: 录入病历
    @PostMapping("/api/medicalRecord/add")
    public String addApi(@RequestParam Long appointmentId,
                         @RequestParam String symptoms,
                         @RequestParam String diagnosis,
                         @RequestParam(required = false) String treatment,
                         @RequestParam(required = false) String remark,
                         HttpSession session, Model model) {
        Long userId = (Long) session.getAttribute("userId");
        String role = (String) session.getAttribute("role");
        if (userId == null || !"DOCTOR".equals(role)) return "redirect:/login"; // R4

        try {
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
            record.setDiagnosis(diagnosis);
            record.setTreatment(treatment);
            record.setRemark(remark);
            record.setVisitTime(LocalDateTime.now());
            record.setArchiveStatus(0);
            record.setCreateTime(LocalDateTime.now());
            record.setDeleted(0);

            medicalRecordService.save(record); 
        } catch (Exception e) {
            model.addAttribute("errorMsg", e.getMessage());
            return "forward:/doctor/medicalRecord/add"; 
        }
        return "redirect:/doctor/medicalRecord/list"; 
    }

    // 【修复R1：新增提交更新接口】
    @PostMapping("/api/medicalRecord/update")
    public String updateApi(MedicalRecord record, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        String role = (String) session.getAttribute("role");
        if (userId == null || !"DOCTOR".equals(role)) return "redirect:/login";

        MedicalRecord dbRecord = medicalRecordService.getById(record.getId());
        if (dbRecord != null && dbRecord.getArchiveStatus() == 0 && dbRecord.getDoctorId().equals(userId)) {
            // 只允许修改这几个字段
            dbRecord.setSymptoms(record.getSymptoms());
            dbRecord.setDiagnosis(record.getDiagnosis());
            dbRecord.setTreatment(record.getTreatment());
            dbRecord.setRemark(record.getRemark());
            medicalRecordService.updateById(dbRecord);
        }
        return "redirect:/doctor/medicalRecord/list"; 
    }

    // 【修复R3：越权删除漏洞】
    @GetMapping("/api/medicalRecord/delete/{id}")
    public String deleteApi(@PathVariable Long id, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        String role = (String) session.getAttribute("role");
        if (userId == null) return "redirect:/login";

        MedicalRecord record = medicalRecordService.getById(id);
        
        // 校验：已归档不可删 + 越权拦截
        if (record != null && record.getArchiveStatus() == 0) {
            if ("ADMIN".equals(role) || ("DOCTOR".equals(role) && record.getDoctorId().equals(userId))) {
                record.setDeleted(1); 
                medicalRecordService.updateById(record);
            } else {
                // 主人越权试图删除，直接踢回主人首页
                return "redirect:/owner/home";
            }
        }
        return "redirect:/doctor/medicalRecord/list"; 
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