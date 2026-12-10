package com.hrm.common.mapper;

import com.hrm.common.entity.ClockRepairApply;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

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

    @Select("SELECT * FROM clock_repair_apply WHERE is_deleted = 0 ORDER BY create_time DESC")
    List<ClockRepairApply> selectAll();

    List<ClockRepairApply> selectExistingSameTargetTime(@Param("userId") Long userId,
                                                         @Param("targetClockTime") java.time.LocalDateTime targetClockTime,
                                                         @Param("excludeId") Long excludeId);

    List<ClockRepairApply> selectOverlapByUserAndRange(@Param("userId") Long userId,
                                                        @Param("startTime") java.time.LocalDateTime startTime,
                                                        @Param("endTime") java.time.LocalDateTime endTime,
                                                        @Param("excludeId") Long excludeId);

}