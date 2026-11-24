package com.pethospital.pet_hospital.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.pethospital.pet_hospital.entity.MedicalRecord;
import com.pethospital.pet_hospital.entity.MedicalStatisticsVO;
import com.pethospital.pet_hospital.entity.Pet;
import com.pethospital.pet_hospital.entity.StatItem;
import com.pethospital.pet_hospital.entity.User;
import com.pethospital.pet_hospital.mapper.MedicalRecordMapper;
import com.pethospital.pet_hospital.mapper.PetMapper;
import com.pethospital.pet_hospital.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class MedicalRecordServiceImpl extends ServiceImpl<MedicalRecordMapper, MedicalRecord> implements MedicalRecordService {

    @Autowired
    private MedicalRecordMapper medicalRecordMapper;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private PetMapper petMapper;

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

    /**
     * P0-1 病历修改：只有未归档（archive_status=0）的病历可改，医生只能改自己的。
     * 只覆盖允许编辑的业务字段，主键/外键/归档状态一律以数据库现有值为准。
     */
    @Override
    public boolean updateRecord(MedicalRecord form, Long currentUserId) {
        if (form == null || form.getId() == null) return false;
        // 诊断不能为空（测试用例：诊断为空被拒）
        if (form.getDiagnosis() == null || form.getDiagnosis().trim().isEmpty()) return false;

        MedicalRecord db = this.getById(form.getId());
        if (db == null) return false;
        if (db.getDeleted() != null && db.getDeleted() == 1) return false;                 // 已删除
        if (!Integer.valueOf(0).equals(db.getArchiveStatus())) return false;               // 已归档不可改
        if (db.getDoctorId() == null || !db.getDoctorId().equals(currentUserId)) return false; // 只能改自己的

        db.setSymptoms(form.getSymptoms());
        db.setDiagnosis(form.getDiagnosis().trim());
        db.setTreatment(form.getTreatment());
        db.setPrescription(form.getPrescription());
        db.setRemark(form.getRemark());
        // L11: 接诊结论可编辑；空值保持原值，避免老数据被覆盖成 NULL
        if (form.getConsultType() != null && !form.getConsultType().trim().isEmpty()) {
            db.setConsultType(form.getConsultType().trim());
        }
        db.setUpdateTime(LocalDateTime.now());
        return this.updateById(db);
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

    /**
     * P1-3 管理员统计：全部用 MyBatis-Plus 的 QueryWrapper + selectCount 实现，
     * 不写复杂 SQL。分组统计用 QueryWrapper.selectMaps（同样是 MP 的 API），
     * 医生名/宠物名在 Java 侧按 ID 回查，避免在 SQL 里 JOIN。
     */
    @Override
    public MedicalStatisticsVO getStatistics() {
        MedicalStatisticsVO vo = new MedicalStatisticsVO();

        // ---- 8 项统计中的数量类：selectCount ----
        Long total = medicalRecordMapper.selectCount(new QueryWrapper<MedicalRecord>().eq("deleted", 0));
        vo.setTotalCount(total == null ? 0L : total);

        LocalDate today = LocalDate.now();
        LocalDateTime dayStart = today.atStartOfDay();
        LocalDateTime dayEnd = today.plusDays(1).atStartOfDay();
        LocalDateTime monthStart = today.withDayOfMonth(1).atStartOfDay();
        LocalDateTime monthEnd = monthStart.plusMonths(1);

        Long todayCount = medicalRecordMapper.selectCount(new QueryWrapper<MedicalRecord>()
                .eq("deleted", 0).ge("create_time", dayStart).lt("create_time", dayEnd));
        Long monthCount = medicalRecordMapper.selectCount(new QueryWrapper<MedicalRecord>()
                .eq("deleted", 0).ge("create_time", monthStart).lt("create_time", monthEnd));
        Long archived = medicalRecordMapper.selectCount(new QueryWrapper<MedicalRecord>()
                .eq("deleted", 0).eq("archive_status", 1));
        Long unarchived = medicalRecordMapper.selectCount(new QueryWrapper<MedicalRecord>()
                .eq("deleted", 0).eq("archive_status", 0));

        vo.setTodayCount(todayCount == null ? 0L : todayCount);
        vo.setMonthCount(monthCount == null ? 0L : monthCount);
        vo.setArchivedCount(archived == null ? 0L : archived);
        vo.setUnarchivedCount(unarchived == null ? 0L : unarchived);

        // ---- 常见诊断 Top5 ----
        List<Map<String, Object>> diagRows = medicalRecordMapper.selectMaps(
                new QueryWrapper<MedicalRecord>()
                        .select("diagnosis, count(*) AS cnt")
                        .eq("deleted", 0)
                        .isNotNull("diagnosis").ne("diagnosis", "")
                        .groupBy("diagnosis").orderByDesc("cnt"));
        List<StatItem> diagStats = new ArrayList<>();
        for (Map<String, Object> row : diagRows) {
            Object name = row.get("diagnosis");
            Object cnt = row.get("cnt");
            diagStats.add(new StatItem(name == null ? "" : name.toString(),
                    cnt instanceof Number ? ((Number) cnt).longValue() : 0L));
            if (diagStats.size() >= 5) break; // 只取 Top5
        }
        vo.setDiagnosisStats(diagStats);

        // ---- 各医生病历数（分组结果按 ID 回查姓名）----
        List<Map<String, Object>> doctorRows = medicalRecordMapper.selectMaps(
                new QueryWrapper<MedicalRecord>()
                        .select("doctor_id AS doctorId, count(*) AS cnt")
                        .eq("deleted", 0).groupBy("doctor_id").orderByDesc("cnt"));
        List<StatItem> doctorStats = new ArrayList<>();
        for (Map<String, Object> row : doctorRows) {
            Object idObj = row.get("doctorId");
            Object cnt = row.get("cnt");
            Long doctorId = idObj instanceof Number ? ((Number) idObj).longValue() : null;
            String name = "医生" + doctorId;
            if (doctorId != null) {
                User u = userMapper.selectById(doctorId);
                if (u != null && u.getRealName() != null && !u.getRealName().isEmpty()) name = u.getRealName();
            }
            doctorStats.add(new StatItem(name, cnt instanceof Number ? ((Number) cnt).longValue() : 0L));
        }
        vo.setDoctorStats(doctorStats);

        // ---- 各宠物病历数（分组结果按 ID 回查名字）----
        List<Map<String, Object>> petRows = medicalRecordMapper.selectMaps(
                new QueryWrapper<MedicalRecord>()
                        .select("pet_id AS petId, count(*) AS cnt")
                        .eq("deleted", 0).groupBy("pet_id").orderByDesc("cnt"));
        List<StatItem> petStats = new ArrayList<>();
        for (Map<String, Object> row : petRows) {
            Object idObj = row.get("petId");
            Object cnt = row.get("cnt");
            Long petId = idObj instanceof Number ? ((Number) idObj).longValue() : null;
            String name = "宠物" + petId;
            if (petId != null) {
                Pet p = petMapper.selectById(petId);
                if (p != null && p.getName() != null && !p.getName().isEmpty()) name = p.getName();
            }
            petStats.add(new StatItem(name, cnt instanceof Number ? ((Number) cnt).longValue() : 0L));
        }
        vo.setPetStats(petStats);

        return vo;
    }
}
