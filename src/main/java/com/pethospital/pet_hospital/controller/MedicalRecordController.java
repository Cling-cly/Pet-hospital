package com.pethospital.pet_hospital.controller;

import com.pethospital.pet_hospital.common.Result;
import com.pethospital.pet_hospital.entity.MedicalRecord;
import com.pethospital.pet_hospital.service.MedicalRecordService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpSession;
import java.util.List;

@RestController
@RequestMapping("/medicalRecord")
public class MedicalRecordController {

   @Autowired
    private MedicalRecordService medicalRecordService;

    // 1. 病历录入
    @PostMapping("/add")
    public Result<?> add(@RequestBody MedicalRecord record, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId"); // 根据你们实际的Session key来写
        if (userId == null) return Result.error("未登录");
        
        medicalRecordService.addRecord(record, userId);
        return Result.success("录入成功"); // 看 A 的代码调整
    }

    // 2. 病历查询
    @GetMapping("/list")
    public Result<List<MedicalRecord>> list(HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        String role = (String) session.getAttribute("role");
        if (userId == null) return Result.error("未登录");

        List<MedicalRecord> list = medicalRecordService.getListByRole(userId, role);
        return Result.success(list);
    }

    // 3. 病历归档
    @PutMapping("/archive/{id}")
    public Result<?> archive(@PathVariable Long id, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        String role = (String) session.getAttribute("role");
        if (userId == null) return Result.error( "未登录");

        boolean success = medicalRecordService.archiveRecord(id, userId, role);
        return success ? Result.success("归档成功") : Result.error("归档失败");
    }
}