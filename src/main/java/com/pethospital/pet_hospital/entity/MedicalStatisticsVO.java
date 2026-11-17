package com.pethospital.pet_hospital.entity;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 管理员端病历统计视图对象
 * 对应技术规范 10.(4) 管理员统计的 7 个统计项
 */
@Data
public class MedicalStatisticsVO {
    /** 病历总数 COUNT(*) */
    private Long totalCount = 0L;
    /** 今日病历数（按 visit_time，空则按 create_time） */
    private Long todayCount = 0L;
    /** 本月病历数（按 visit_time，空则按 create_time） */
    private Long monthCount = 0L;
    /** 已归档数量 archive_status = 1 */
    private Long archivedCount = 0L;
    /** 未归档数量 archive_status = 0 */
    private Long unarchivedCount = 0L;
    /** 常见诊断 TOP10（diagnosis 分组统计） */
    private List<StatItem> diagnosisStats = new ArrayList<>();
    /** 各医生病历数（doctor_id 分组统计） */
    private List<StatItem> doctorStats = new ArrayList<>();
    /** 各宠物病历数（pet_id 分组统计） */
    private List<StatItem> petStats = new ArrayList<>();
}
