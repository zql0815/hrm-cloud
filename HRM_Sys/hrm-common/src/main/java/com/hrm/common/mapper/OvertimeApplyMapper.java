package com.hrm.common.mapper;

import com.hrm.common.entity.OvertimeApply;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface OvertimeApplyMapper {
    List<OvertimeApply> selectAll();

    void insert(OvertimeApply overtimeApply);

    void update(OvertimeApply overtimeApply);

    OvertimeApply selectById(@Param("id") Integer id);

    void deleteById(@Param("id") Integer id);

    List<OvertimeApply> selectByUserId(@Param("userId") Integer userId);

    List<OvertimeApply> selectApprovedByUserAndDate(@Param("userId") Long userId,
                                                    @Param("date") LocalDate date);

    int countActiveByUserAndDate(@Param("userId") Integer userId,
                                 @Param("date") LocalDate date);

    List<OvertimeApply> selectApprovedByUserAndTimeRange(@Param("userId") Integer userId,
                                                         @Param("startTime") LocalDateTime startTime,
                                                         @Param("endTime") LocalDateTime endTime);

    List<OvertimeApply> selectOverlapByUserAndRange(@Param("userId") Integer userId,
                                                     @Param("startTime") LocalDateTime startTime,
                                                     @Param("endTime") LocalDateTime endTime,
                                                     @Param("excludeId") Integer excludeId);

}