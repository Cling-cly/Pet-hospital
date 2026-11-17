package com.pethospital.pet_hospital.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 统计项：分组统计的名称与数量
 * 用于常见诊断、各医生病历数、各宠物病历数
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class StatItem {
    /** 分组名称（诊断名 / 医生姓名 / 宠物名） */
    private String name;
    /** 该分组对应的病历数量 */
    private Long count;
}
