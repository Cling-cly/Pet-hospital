package com.pethospital.pet_hospital.service; // 如果直接放 service 下，改包名

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.pethospital.pet_hospital.entity.MedicalRecord;
import com.pethospital.pet_hospital.mapper.MedicalRecordMapper;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class MedicalRecordServiceImpl extends ServiceImpl<MedicalRecordMapper, MedicalRecord> implements MedicalRecordService {

    @Override
    public boolean addRecord(MedicalRecord record, Long currentUserId) {
        record.setDoctorId(currentUserId); // 当前医生ID
        record.setArchiveStatus(0); // 默认未归档
        record.setCreateTime(LocalDateTime.now());
        record.setUpdateTime(LocalDateTime.now());
        record.setDeleted(0);
        return this.save(record);
    }

    @Override
    public List<MedicalRecord> getListByRole(Long currentUserId, String role) {
        LambdaQueryWrapper<MedicalRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MedicalRecord::getDeleted, 0);

        if ("DOCTOR".equals(role)) {
            wrapper.eq(MedicalRecord::getDoctorId, currentUserId); // 医生看自己
        } else if ("OWNER".equals(role)) {
            wrapper.eq(MedicalRecord::getOwnerId, currentUserId); // 主人看自己
        }
        wrapper.orderByDesc(MedicalRecord::getVisitTime);
        return this.list(wrapper);
    }

    @Override
    public boolean archiveRecord(Long id, Long currentUserId, String role) {
        MedicalRecord record = this.getById(id);
        if (record == null) return false;

        // 只有医生和管理员可以归档，宠物主人一律拒绝
        if (!"ADMIN".equals(role) && !"DOCTOR".equals(role)) {
            return false;
        }
        // 医生只能归档自己的病历，管理员可归档全部
        if ("DOCTOR".equals(role) && !record.getDoctorId().equals(currentUserId)) {
            return false;
        }

        record.setArchiveStatus(1); // 1 代表已归档
        record.setArchiveTime(LocalDateTime.now());
        record.setUpdateTime(LocalDateTime.now());
        return this.updateById(record);
    }
}