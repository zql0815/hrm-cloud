package com.hrm.common.mapper;

import com.hrm.common.entity.SysSchedule;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SysScheduleMapper {

    SysSchedule selectById(@Param("id") Long id);

    List<SysSchedule> selectAll();

    List<SysSchedule> selectList(@Param("scheduleName") String scheduleName);

    SysSchedule selectByName(@Param("scheduleName") String scheduleName);

    SysSchedule selectByNameExcludeSelf(@Param("scheduleName") String scheduleName,
                                         @Param("excludeId") Long excludeId);

    int insert(SysSchedule schedule);

    int update(SysSchedule schedule);

    int softDeleteById(@Param("id") Long id);

    int countUserScheduleByScheduleId(@Param("scheduleId") Long scheduleId);
}