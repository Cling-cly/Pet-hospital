package com.pethospital.pet_hospital.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.pethospital.pet_hospital.entity.MedicalRecord;
import java.util.List;

public interface MedicalRecordService extends IService<MedicalRecord> {
    boolean addRecord(MedicalRecord record, Long currentUserId);
    List<MedicalRecord> getListByRole(Long currentUserId, String role);
    boolean archiveRecord(Long id, Long currentUserId, String role);
}