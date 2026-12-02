package com.hrm.common.mapper;

import com.hrm.common.entity.SysSchedule;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SysScheduleMapper {

    SysSchedule selectById(@Param("id") Long id);

    List<SysSchedule> selectAll();
}