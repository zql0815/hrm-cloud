package com.hrm.client.service;

import com.hrm.common.entity.AttendanceClockLog;

import java.time.LocalDateTime;
import java.util.List;

public interface AttendanceClockLogService {
    void insert(AttendanceClockLog attendanceClockLog);
    List<AttendanceClockLog> selectByUserAndDate(Integer userId, LocalDateTime startTime, LocalDateTime endTime);
}
