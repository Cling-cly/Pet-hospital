package com.pethospital.pet_hospital.entity;

import lombok.Data;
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