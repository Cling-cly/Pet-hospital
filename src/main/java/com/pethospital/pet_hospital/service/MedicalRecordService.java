package com.pethospital.pet_hospital.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.pethospital.pet_hospital.entity.MedicalRecord;
import com.pethospital.pet_hospital.entity.MedicalStatisticsVO;
import java.util.List;

public interface MedicalRecordService extends IService<MedicalRecord> {
    boolean addRecord(MedicalRecord record, Long currentUserId);
    List<MedicalRecord> getListByRole(Long currentUserId, String role);
    /** P0-1 修改病历：仅未归档、且医生只能改自己的 */
    boolean updateRecord(MedicalRecord form, Long currentUserId);
    boolean archiveRecord(Long id, Long currentUserId, String role);

    /** 管理员端病历统计 */
    MedicalStatisticsVO getStatistics();
}