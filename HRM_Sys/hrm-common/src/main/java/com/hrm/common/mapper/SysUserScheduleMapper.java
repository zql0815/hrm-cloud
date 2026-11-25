package com.hrm.common.mapper;

import com.hrm.common.entity.SysUserSchedule;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SysUserScheduleMapper {
    void insert(SysUserSchedule sysUserSchedule);
}