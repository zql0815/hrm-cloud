package com.hrm.common.mapper;

import com.hrm.common.entity.SysUserSchedule;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface SysUserScheduleMapper {

    void insert(SysUserSchedule sysUserSchedule);

    void batchInsert(@Param("list") List<SysUserSchedule> list);

    SysUserSchedule selectByUserAndDate(@Param("userId") Integer userId, @Param("date") LocalDate date);

    List<SysUserSchedule> selectByUserId(@Param("userId") Integer userId);

    List<SysUserSchedule> selectByUserAndDateRange(@Param("userId") Integer userId,
                                                   @Param("startDate") LocalDate startDate,
                                                   @Param("endDate") LocalDate endDate);

    List<SysUserSchedule> selectList(@Param("userId") Integer userId,
                                     @Param("deptId") Long deptId,
                                     @Param("scheduleId") Long scheduleId);

    SysUserSchedule selectById(@Param("id") Long id);

    SysUserSchedule selectConflictByUserAndRange(@Param("userId") Integer userId,
                                                 @Param("effectiveDate") LocalDate effectiveDate,
                                                 @Param("expireDate") LocalDate expireDate,
                                                 @Param("excludeId") Long excludeId);

    /**
     * 查某人在 [startDate, endDate] 区间内有交集的所有排班记录（按生效日期升序）。
     * 用于部门级排班时的区间拆分。
     */
    List<SysUserSchedule> selectOverlapList(@Param("userId") Integer userId,
                                            @Param("startDate") LocalDate startDate,
                                            @Param("endDate") LocalDate endDate);

    /**
     * 按 (user_id, effective_date) 唯一键写入：已存在就覆盖班次和失效日期并复活，
     * 不存在就新增。区间拆分时不会撞唯一键。
     */
    int insertOrRevive(@Param("userId") Integer userId,
                       @Param("scheduleId") Long scheduleId,
                       @Param("effectiveDate") LocalDate effectiveDate,
                       @Param("expireDate") LocalDate expireDate);

    int update(SysUserSchedule sysUserSchedule);

    int softDeleteById(@Param("id") Long id);
}