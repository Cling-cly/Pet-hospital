package com.pethospital.pet_hospital.controller;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

import com.pethospital.pet_hospital.entity.MedicalRecord;
import com.pethospital.pet_hospital.service.MedicalRecordService;

import jakarta.servlet.http.HttpSession;

@Controller 
public class MedicalRecordController {

    @Autowired
    private MedicalRecordService medicalRecordService;

    // ================== 1. 页面跳转 (返回 HTML) ==================

    // 管理员查看全部病历页面
    @GetMapping("/admin/medicalRecord/list")
    public String adminList(Model model, HttpSession session) {
        // 拦截器已保证登录，这里直接从 Session 取真实身份
        Long userId = (Long) session.getAttribute("userId");
        String role = (String) session.getAttribute("role");

        List<MedicalRecord> list = medicalRecordService.getListByRole(userId, role);
        model.addAttribute("recordList", list);
        return "admin/medical-record-list"; // 返回 templates/admin/medical-record-list.html
    }

    // 医生查看自己的病历 + 跳转录入页
    @GetMapping("/doctor/medicalRecord/list")
    public String doctorList(Model model, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        String role = (String) session.getAttribute("role");

        List<MedicalRecord> list = medicalRecordService.getListByRole(userId, role);
        model.addAttribute("recordList", list);
        return "doctor/medical-record-list"; 
    }

    // 医生录入病历页面
    @GetMapping("/doctor/medicalRecord/add")
    public String addPage() {
        return "doctor/medical-record-add"; // 返回 templates/doctor/medical-record-add.html
    }

       // 宠物主人查看自己宠物的病历
    @GetMapping("/owner/medicalRecord/list")
    public String ownerList(Model model, HttpSession session) {
        
        Long userId = (Long) session.getAttribute("userId");
        String role = (String) session.getAttribute("role");

        // 真实查库
        List<MedicalRecord> list = medicalRecordService.getListByRole(userId, role);
        
        // 把数据塞进 model
        model.addAttribute("recordList", list);
        
        // 返回 HTML 页面
        return "owner/medical-record-list"; 
    }

    // ================== 2. API 接口 (返回 Result) ==================

    // 录入病历接口 (表单提交)
    @PostMapping("/api/medicalRecord/add")
    public String addApi(MedicalRecord record, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        String role = (String) session.getAttribute("role");

        // 只有医生能写病历，防止宠物主人/管理员误提交
        if (!"DOCTOR".equals(role)) {
            return "redirect:/doctor/home";
        }
        // 后端兜底校验：诊断必填
        if (record.getDiagnosis() == null || record.getDiagnosis().trim().isEmpty()) {
            return "redirect:/doctor/medicalRecord/add";
        }

        record.setVisitTime(LocalDateTime.now());
        medicalRecordService.addRecord(record, userId);
        
        // 录入成功后，重定向回医生列表页
        return "redirect:/doctor/medicalRecord/list"; 
    }

    // 归档接口
    @GetMapping("/api/medicalRecord/archive/{id}")
    public String archiveApi(@PathVariable Long id, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        String role = (String) session.getAttribute("role");

        medicalRecordService.archiveRecord(id, userId, role);
        
        // 根据角色重定向回对应的列表页
        if ("ADMIN".equals(role)) {
            return "redirect:/admin/medicalRecord/list";
        }
        return "redirect:/doctor/medicalRecord/list";
    }
}