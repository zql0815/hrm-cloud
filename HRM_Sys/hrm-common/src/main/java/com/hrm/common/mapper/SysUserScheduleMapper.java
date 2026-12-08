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

    int update(SysUserSchedule sysUserSchedule);

    int softDeleteById(@Param("id") Long id);
}