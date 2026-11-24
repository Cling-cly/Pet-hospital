package com.pethospital.pet_hospital.entity;

import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class MedicalRecordVO {
    private Long id;
    // L9: 业务病历号（列表显示用它，id 仅作内部主键）
    private String recordNo;
    private Long appointmentId;
    private Long petId;
    private String petName;
    private Long doctorId;
    private String doctorName;
    private Long ownerId;
    private String ownerName;
    // L10: 主人用户名（唯一标识，用于区分重名主人）
    private String ownerUsername;
    // L11: 接诊结论 TREATED / CONSULT_ONLY / REFERRAL
    private String consultType;
    private String symptoms;
    private String diagnosis;
    private String treatment;
    private String prescription;
    private String remark;
    private LocalDateTime visitTime;
    // L8: 就诊日期回退来源（visit_time 为空时用预约的 appointment_date）
    private LocalDate appointmentDate;
    private Integer archiveStatus;
    private LocalDateTime archiveTime;
    private LocalDateTime createTime;
}