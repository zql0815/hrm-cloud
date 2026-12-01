package com.hrm.common.mapper;

import com.hrm.common.entity.ClockRepairApply;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface ClockRepairApplyMapper {

    void insert(ClockRepairApply clockRepairApply);

    void update(ClockRepairApply clockRepairApply);

    ClockRepairApply selectById(@Param("id") Long id);

    List<ClockRepairApply> selectByUserId(@Param("userId") Long userId);

    List<ClockRepairApply> selectApprovedByUserAndDate(@Param("userId") Long userId,
                                                       @Param("date") LocalDate date);
}