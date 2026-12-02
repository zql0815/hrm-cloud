package com.hrm.common.mapper;

import com.hrm.common.entity.SysUserSchedule;
import org.apache.ibatis.annotations.Mapper;

import java.time.LocalDate;

@Mapper
public interface SysUserScheduleMapper {
    void insert(SysUserSchedule sysUserSchedule);

    SysUserSchedule selectByUserAndDate(Long userId, LocalDate date);

}