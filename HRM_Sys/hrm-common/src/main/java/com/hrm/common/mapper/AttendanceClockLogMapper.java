package com.hrm.common.mapper;

import com.hrm.common.entity.AttendanceClockLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface AttendanceClockLogMapper {

    void insert(AttendanceClockLog attendanceClockLog);

    List<AttendanceClockLog> selectByUserAndDate(@Param("userId") Long userId,
                                                  @Param("startTime") LocalDateTime startTime,
                                                  @Param("endTime") LocalDateTime endTime);

    List<Map<String, Object>> selectAdminClockLogList(@Param("deptId") Long deptId,
                                                      @Param("clockType") String clockType,
                                                      @Param("startTime") LocalDateTime startTime,
                                                      @Param("endTime") LocalDateTime endTime,
                                                      @Param("keyword") String keyword);

}