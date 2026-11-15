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
        List<MedicalRecordVO> list = medicalRecordMapper.selectRecordList(userId, null, keyword, archiveStatus);
        model.addAttribute("recordList", list);
        model.addAttribute("keyword", keyword);
        model.addAttribute("archiveStatus", archiveStatus);
        return "doctor/medical-record-list"; 
    }

    // L1: 医生录入页（带下拉框）
    @GetMapping("/doctor/medicalRecord/add")
    public String addPage(Model model, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) userId = 2L;
        
        // 查下拉列表
        List<MedicalRecordVO> apptList = medicalRecordMapper.selectAvailableAppointments(userId);
        model.addAttribute("apptList", apptList);
        return "doctor/medical-record-add"; 
    }

    // L6: 宠物主人查看
    @GetMapping("/owner/medicalRecord/list")
    public String ownerList(Model model, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        List<MedicalRecordVO> list = medicalRecordMapper.selectRecordList(null, userId, null, null);
        model.addAttribute("recordList", list);
        return "owner/medical-record-list"; 
    }

    // ================== 2. API 接口 ==================

    // L1 & L2 & L3: 录入病历（防篡改校验）
    @PostMapping("/api/medicalRecord/add")
    public String addApi(@RequestParam Long appointmentId,
                         @RequestParam String symptoms,
                         @RequestParam String diagnosis,
                         @RequestParam(required = false) String treatment,
                         @RequestParam(required = false) String remark,
                         HttpSession session, Model model) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) userId = 2L;

        try {
            // 去数据库反查预约
            Appointment appt = appointmentMapper.selectById(appointmentId);
            if (appt == null || appt.getStatus() != 1) throw new RuntimeException("预约不存在或未就诊！");
            if (!appt.getDoctorId().equals(userId)) throw new RuntimeException("越权：这不是你的接诊记录！");

            // 组装，忽略前端传的 petId/ownerId，全部用数据库的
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
            return "forward:/doctor/medicalRecord/add"; // 失败就带错误信息回录入页
        }
        return "redirect:/doctor/medicalRecord/list"; 
    }

    // L4: 软删除（只能删未归档的）
    @GetMapping("/api/medicalRecord/delete/{id}")
    public String deleteApi(@PathVariable Long id) {
        MedicalRecord record = medicalRecordService.getById(id);
        if (record != null && record.getArchiveStatus() == 0) {
            record.setDeleted(1); 
            medicalRecordService.updateById(record);
        }
        return "redirect:/doctor/medicalRecord/list"; 
    }

    // L5: 归档
    @GetMapping("/api/medicalRecord/archive/{id}")
    public String archiveApi(@PathVariable Long id, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        String role = (String) session.getAttribute("role");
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
        return "redirect:/error"; 
    }
}