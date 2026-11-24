package com.pethospital.pet_hospital.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.pethospital.pet_hospital.entity.Appointment;
import com.pethospital.pet_hospital.entity.MedicalRecord;
import com.pethospital.pet_hospital.entity.MedicalRecordVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import java.util.List;

@Mapper
public interface MedicalRecordMapper extends BaseMapper<MedicalRecord> {

    // L1: 查询下拉框（当前医生、已就诊、且没写过病历的预约，带出宠物名和主人名）
    // F8: 增加 appointment_date —— 病历号 P{petId}-{yyyyMMdd}-{序号} 需要"当日"日期，源头是预约的就诊日期
    @Select("SELECT a.id AS id, p.name AS petName, u.real_name AS ownerName, a.pet_id AS petId, a.owner_id AS ownerId, " +
            "a.appointment_date AS appointmentDate " +
            "FROM appointment a " +
            "LEFT JOIN pet p ON a.pet_id = p.id " +
            "LEFT JOIN [user] u ON a.owner_id = u.id " +
            "WHERE a.doctor_id = #{doctorId} AND a.status = 1 " +
            "AND a.id NOT IN (SELECT appointment_id FROM medical_record WHERE deleted = 0)")
    List<MedicalRecordVO> selectAvailableAppointments(@Param("doctorId") Long doctorId);

    // L6: 列表查询（带宠物名、主人名，支持关键字和归档状态过滤）
    @Select("<script>" +
            "SELECT m.id, m.record_no, m.appointment_id, m.pet_id, p.name AS petName, m.doctor_id, " +
            "m.owner_id, u.real_name AS ownerName, u.username AS ownerUsername, " +
            "m.consult_type, m.symptoms, m.diagnosis, m.treatment, m.prescription, m.remark, " +
            "m.visit_time, a.appointment_date AS appointmentDate, m.archive_status, m.archive_time " +
            "FROM medical_record m " +
            "LEFT JOIN pet p ON m.pet_id = p.id " +
            "LEFT JOIN [user] u ON m.owner_id = u.id " +
            "LEFT JOIN appointment a ON m.appointment_id = a.id " +
            "WHERE m.deleted = 0 " +
            "<if test='doctorId != null'> AND m.doctor_id = #{doctorId} </if>" +
            "<if test='ownerId != null'> AND m.owner_id = #{ownerId} </if>" +
            "<if test='keyword != null and keyword != \"\"'> AND (m.diagnosis LIKE '%' + #{keyword} + '%' OR p.name LIKE '%' + #{keyword} + '%') </if>" +
            "<if test='archiveStatus != null'> AND m.archive_status = #{archiveStatus} </if>" +
            "ORDER BY m.visit_time DESC" +
            "</script>")
    List<MedicalRecordVO> selectRecordList(@Param("doctorId") Long doctorId,
                                           @Param("ownerId") Long ownerId,
                                           @Param("keyword") String keyword,
                                           @Param("archiveStatus") Integer archiveStatus);

    // ============ 管理员统计说明 ============
    // 统计功能已按要求改用 MyBatis-Plus 的 QueryWrapper + selectCount 实现，
    // 见 MedicalRecordServiceImpl#getStatistics()，此处不写复杂 SQL。

    // ============ 病历详情（按角色鉴权） ============

    // 详情查询：doctorId / ownerId 为空则不限制；有值则强制过滤，防止越权查看
    @Select("<script>" +
            "SELECT m.id, m.record_no, m.appointment_id, m.pet_id, p.name AS petName, m.doctor_id, " +
            "u.real_name AS doctorName, m.owner_id, ou.real_name AS ownerName, ou.username AS ownerUsername, " +
            "m.consult_type, m.symptoms, m.diagnosis, m.treatment, m.prescription, m.remark, " +
            "m.visit_time, a.appointment_date AS appointmentDate, m.archive_status, m.archive_time, m.create_time " +
            "FROM medical_record m " +
            "LEFT JOIN pet p ON m.pet_id = p.id " +
            "LEFT JOIN [user] u ON m.doctor_id = u.id " +
            "LEFT JOIN [user] ou ON m.owner_id = ou.id " +
            "LEFT JOIN appointment a ON m.appointment_id = a.id " +
            "WHERE m.id = #{id} AND m.deleted = 0 " +
            "<if test='doctorId != null'> AND m.doctor_id = #{doctorId} </if>" +
            "<if test='ownerId != null'> AND m.owner_id = #{ownerId} </if>" +
            "</script>")
    MedicalRecordVO selectRecordDetail(@Param("id") Long id,
                                       @Param("doctorId") Long doctorId,
                                       @Param("ownerId") Long ownerId);
}