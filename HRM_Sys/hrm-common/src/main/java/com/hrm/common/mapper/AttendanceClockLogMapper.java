package com.hrm.common.mapper;

import com.hrm.common.entity.AttendanceClockLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface AttendanceClockLogMapper {

    void insert(AttendanceClockLog attendanceClockLog);



    List<AttendanceClockLog> selectByUserAndDate(@Param("userId") Integer userId,
                                                  @Param("startTime") LocalDateTime startTime,
                                                  @Param("endTime") LocalDateTime endTime);

}