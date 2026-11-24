package com.pethospital.pet_hospital.entity;

import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class MedicalRecordVO {
    private Long id;
    private Long appointmentId;
    private Long petId;
    private String petName;
    private Long doctorId;
    private String doctorName;
    private Long ownerId;
    private String ownerName;
    // F8: 预约的就诊日期（yyyy-MM-dd），供病历号 P{petId}-{yyyyMMdd}-{序号} 生成使用
    private LocalDate appointmentDate;
    private String symptoms;
    private String diagnosis;
    private String treatment;
    private String prescription;
    private String remark;
    private LocalDateTime visitTime;
    private Integer archiveStatus;
    private LocalDateTime archiveTime;
    private LocalDateTime createTime;
}