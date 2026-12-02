package com.hrm.client.service;

import com.hrm.common.entity.AttendanceClockLog;

import java.time.LocalDateTime;
import java.util.List;

public interface AttendanceClockLogService {

    void clockIn(AttendanceClockLog attendanceClockLog);

    List<AttendanceClockLog> selectByUserAndDate(Long userId, LocalDateTime startTime, LocalDateTime endTime);
}