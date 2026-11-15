package com.pethospital.pet_hospital.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.pethospital.pet_hospital.entity.DoctorSchedule;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface DoctorScheduleMapper extends BaseMapper<DoctorSchedule> {

    // 条件扣号源：只有「未停诊且还有剩余名额」时才会更新成功，更新行数为 0 说明号源被抢完
    // 两条并发请求同时扣号只会有一个成功，防止超卖（配合 Service 层 @Transactional 使用）
    @Update("UPDATE doctor_schedule SET booked_num = booked_num + 1 " +
            "WHERE id = #{id} AND status = 1 AND booked_num < total_num")
    int increaseBooked(@Param("id") Long id);

    // 条件回退号源：只有已约人数大于 0 时才减，防止减成负数
    @Update("UPDATE doctor_schedule SET booked_num = booked_num - 1 " +
            "WHERE id = #{id} AND booked_num > 0")
    int decreaseBooked(@Param("id") Long id);
}
