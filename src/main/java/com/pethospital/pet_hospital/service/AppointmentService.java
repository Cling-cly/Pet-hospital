package com.pethospital.pet_hospital.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.pethospital.pet_hospital.entity.Appointment;
import com.pethospital.pet_hospital.entity.DoctorSchedule;
import com.pethospital.pet_hospital.mapper.AppointmentMapper;
import com.pethospital.pet_hospital.mapper.DoctorScheduleMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class AppointmentService {

    // 预约状态常量：0 待就诊 / 1 已就诊 / 2 已取消 / 3 已过期
    public static final int STATUS_WAIT = 0;
    public static final int STATUS_VISITED = 1;
    public static final int STATUS_CANCELED = 2;
    public static final int STATUS_EXPIRED = 3;

    @Autowired
    private AppointmentMapper appointmentMapper;

    @Autowired
    private DoctorScheduleMapper scheduleMapper;

    // ==================== 提交预约 ====================
    // F1：只用 scheduleId 反查排班，日期、时段、医生全部以排班表为准，不信任前端传值
    // F4：@Transactional 保证「插入预约 + 扣号源」要么都成功要么都回滚，防止并发超卖
    @Transactional
    public String addAppointment(Appointment app) {
        if (app.getPetId() == null) {
            return "请先选择宠物";
        }
        if (app.getScheduleId() == null) {
            return "请选择要预约的排班";
        }

        DoctorSchedule schedule = scheduleMapper.selectById(app.getScheduleId());
        if (schedule == null || schedule.getStatus() == 0) {
            return "排班不存在或已停诊";
        }

        // 排班时段已过（日期+结束时间早于当前时间）不允许预约
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime end = parseEndTime(schedule.getScheduleDate(), schedule.getTimeSlot());
        if (end != null && end.isBefore(now)) {
            return "该排班的时段已过，不能再预约";
        }

        if (schedule.getBookedNum() >= schedule.getTotalNum()) {
            return "号源已满";
        }

        // 关键（F1）：日期、时段、医生全部从排班表取，前端传的这三个字段一律忽略
        app.setDoctorId(schedule.getDoctorId());
        app.setAppointmentDate(schedule.getScheduleDate());
        app.setTimeSlot(schedule.getTimeSlot());

        // 冲突检测：同一只宠物在同一医生同一时段不能重复预约（排除已取消、已过期的记录）
        // 注意：LocalDate 直接传给 SQL Server 驱动会被当作 varbinary，
        // 与 date 列比较报「数据类型不兼容」，所以转成 yyyy-MM-dd 字符串让数据库自动转换
        QueryWrapper<Appointment> query = new QueryWrapper<>();
        query.eq("doctor_id", app.getDoctorId())
             .eq("appointment_date", app.getAppointmentDate().toString())
             .eq("time_slot", app.getTimeSlot())
             .eq("pet_id", app.getPetId())
             .ne("status", STATUS_CANCELED)
             .ne("status", STATUS_EXPIRED);
        if (appointmentMapper.selectCount(query) > 0) {
            return "该宠物在此时段已预约过，请勿重复提交";
        }

        app.setStatus(STATUS_WAIT);
        app.setCreateTime(now);
        appointmentMapper.insert(app);

        // F4：条件更新扣号源（WHERE booked_num < total_num）。
        // 更新行数为 0 说明号源在并发下被抢完 → 抛异常让整个事务回滚（插入的预约也会被撤销）
        int rows = scheduleMapper.increaseBooked(schedule.getId());
        if (rows == 0) {
            throw new RuntimeException("号源已满，请选择其他排班");
        }
        return "success";
    }

    // ==================== 取消预约 ====================
    // F3：主人只能取消自己名下的预约；管理员可以取消全部；医生不允许取消
    public String cancelAppointment(Long id, Long currentUserId, String role) {
        if (currentUserId == null) {
            return "未登录或无权限";
        }
        Appointment app = appointmentMapper.selectById(id);
        if (app == null) {
            return "预约记录不存在";
        }
        if (app.getStatus() != STATUS_WAIT) {
            return "只能取消待就诊的预约";
        }
        if ("OWNER".equals(role)) {
            if (!currentUserId.equals(app.getOwnerId())) {
                return "无权取消他人的预约";
            }
        } else if (!"ADMIN".equals(role)) {
            return "医生不能取消预约，请联系宠物主人或管理员";
        }

        app.setStatus(STATUS_CANCELED);
        appointmentMapper.updateById(app);

        // 号源回退（条件更新，防止减成负数）
        scheduleMapper.decreaseBooked(app.getScheduleId());
        return "success";
    }

    // ==================== 改约 ====================
    // 流程：校验新排班可约 → 新排班号源 +1 → 原排班号源 -1 → 更新预约的排班/日期/时段/医生
    // 已就诊 / 已取消 / 已过期的预约不能改约
    @Transactional
    public String rescheduleAppointment(Long id, Long newScheduleId, Long currentUserId, String role) {
        if (currentUserId == null) {
            return "未登录或无权限";
        }
        Appointment app = appointmentMapper.selectById(id);
        if (app == null) {
            return "预约记录不存在";
        }
        // F3：主人只能改自己的预约；管理员可以改全部
        if ("OWNER".equals(role)) {
            if (!currentUserId.equals(app.getOwnerId())) {
                return "无权改约他人的预约";
            }
        } else if (!"ADMIN".equals(role) && !"DOCTOR".equals(role)) {
            return "未登录或无权限";
        }
        if (app.getStatus() != STATUS_WAIT) {
            return "只有「待就诊」的预约才能改约（已就诊/已取消/已过期均不可改约）";
        }
        if (newScheduleId == null) {
            return "请选择要改约到的新排班";
        }
        if (newScheduleId.equals(app.getScheduleId())) {
            return "新排班和当前排班相同，无需改约";
        }

        DoctorSchedule newSch = scheduleMapper.selectById(newScheduleId);
        if (newSch == null || newSch.getStatus() == 0) {
            return "新排班不存在或已停诊";
        }
        LocalDateTime end = parseEndTime(newSch.getScheduleDate(), newSch.getTimeSlot());
        if (end != null && end.isBefore(LocalDateTime.now())) {
            return "新排班的时段已过，不能改约";
        }
        if (newSch.getBookedNum() >= newSch.getTotalNum()) {
            return "新排班号源已满";
        }

        // 冲突检测：这只宠物在新时段是否已有别的预约（排除已取消、已过期，也排除本条自己）
        QueryWrapper<Appointment> query = new QueryWrapper<>();
        query.eq("doctor_id", newSch.getDoctorId())
             .eq("appointment_date", newSch.getScheduleDate().toString())
             .eq("time_slot", newSch.getTimeSlot())
             .eq("pet_id", app.getPetId())
             .ne("status", STATUS_CANCELED)
             .ne("status", STATUS_EXPIRED)
             .ne("id", id);
        if (appointmentMapper.selectCount(query) > 0) {
            return "该宠物在新时段已有预约，请换一个时段";
        }

        // 先扣新排班号源（条件更新，行数为 0 → 抛异常回滚，什么都没发生）
        int rows = scheduleMapper.increaseBooked(newScheduleId);
        if (rows == 0) {
            throw new RuntimeException("新排班号源已满，请选择其他排班");
        }
        // 再释放原排班号源
        scheduleMapper.decreaseBooked(app.getScheduleId());

        // 最后更新预约记录本身（医生/日期/时段/排班 id 全部以新排班为准）
        app.setScheduleId(newSch.getId());
        app.setDoctorId(newSch.getDoctorId());
        app.setAppointmentDate(newSch.getScheduleDate());
        app.setTimeSlot(newSch.getTimeSlot());
        appointmentMapper.updateById(app);
        return "success";
    }

    // ==================== 标记已就诊 ====================
    // F3：医生只能操作 doctor_id 是自己的预约
    public String markVisited(Long id, Long currentDoctorId) {
        if (currentDoctorId == null) {
            return "未登录或无权限";
        }
        Appointment app = appointmentMapper.selectById(id);
        if (app == null) {
            return "预约记录不存在";
        }
        if (app.getStatus() != STATUS_WAIT) {
            return "只有「待就诊」的预约才能标记为已就诊";
        }
        if (!currentDoctorId.equals(app.getDoctorId())) {
            return "只能操作自己名下的预约";
        }
        app.setStatus(STATUS_VISITED);
        appointmentMapper.updateById(app);
        return "success";
    }

    // ==================== 预约过期处理 ====================
    // 把 status=0 且「日期+时段结束时间」已早于当前时间的预约批量改成 status=3（已过期）
    // 采用「查询前先批量更新」的方案（组长推荐，简单可靠）：每次查列表前先刷一遍
    public void markExpired() {
        List<Appointment> pending = appointmentMapper.selectList(
                new QueryWrapper<Appointment>().eq("status", STATUS_WAIT));
        if (pending.isEmpty()) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        List<Long> expiredIds = new ArrayList<>();
        for (Appointment a : pending) {
            LocalDateTime end = parseEndTime(a.getAppointmentDate(), a.getTimeSlot());
            if (end != null && end.isBefore(now)) {
                expiredIds.add(a.getId());
            }
        }
        if (!expiredIds.isEmpty()) {
            Appointment upd = new Appointment();
            upd.setStatus(STATUS_EXPIRED);
            appointmentMapper.update(upd, new QueryWrapper<Appointment>().in("id", expiredIds));
        }
    }

    // ==================== 查询接口 ====================
    // 按宠物主人查询他名下的所有预约（主人端「我的预约」用）
    public List<Appointment> getByOwnerId(Long ownerId) {
        markExpired(); // 查询前先把过期的刷成 status=3
        QueryWrapper<Appointment> query = new QueryWrapper<>();
        query.eq("owner_id", ownerId).orderByDesc("id");
        return appointmentMapper.selectList(query);
    }

    // 按医生查询他的预约列表（医生端用）
    public List<Appointment> getByDoctorId(Long doctorId) {
        markExpired();
        QueryWrapper<Appointment> query = new QueryWrapper<>();
        query.eq("doctor_id", doctorId).orderByDesc("id");
        return appointmentMapper.selectList(query);
    }

    // 查询全部预约（管理员端用）
    public List<Appointment> getAll() {
        markExpired();
        QueryWrapper<Appointment> query = new QueryWrapper<>();
        query.orderByDesc("id");
        return appointmentMapper.selectList(query);
    }

    // F6：管理员预约筛选（状态 + 日期区间 + 医生，参数都可以为空=不筛选）
    public List<Appointment> getAllFiltered(Integer status, String startDate, String endDate, Long doctorId) {
        markExpired();
        QueryWrapper<Appointment> query = new QueryWrapper<>();
        if (status != null) {
            query.eq("status", status);
        }
        if (startDate != null && !startDate.isEmpty()) {
            query.ge("appointment_date", startDate); // 传字符串，数据库自动转 date
        }
        if (endDate != null && !endDate.isEmpty()) {
            query.le("appointment_date", endDate);
        }
        if (doctorId != null) {
            query.eq("doctor_id", doctorId);
        }
        query.orderByDesc("id");
        return appointmentMapper.selectList(query);
    }

    // F5⑤：主人预约页可约的排班 = 今天及以后 + 未停诊 + 还有号
    public List<DoctorSchedule> getAvailableSchedules() {
        QueryWrapper<DoctorSchedule> query = new QueryWrapper<>();
        query.eq("status", 1)
             .ge("schedule_date", LocalDate.now().toString())
             .apply("booked_num < total_num")
             .orderByAsc("schedule_date", "time_slot");
        return scheduleMapper.selectList(query);
    }

    // ==================== 工具方法 ====================
    // 把「日期 + 时间段(如 09:00-10:00)」解析成该时段的结束时间
    // 兼容中文全角冒号（：）；解析失败返回 null（当作未过期处理，不影响主流程）
    private LocalDateTime parseEndTime(LocalDate date, String timeSlot) {
        try {
            if (date == null || timeSlot == null || !timeSlot.contains("-")) {
                return null;
            }
            String end = timeSlot.split("-")[1].trim().replace('：', ':');
            return date.atTime(LocalTime.parse(end));
        } catch (Exception e) {
            return null;
        }
    }
}
