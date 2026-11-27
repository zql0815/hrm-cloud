package com.hrm.client.service.impl;

import com.hrm.client.service.AttendanceClockLogService;
import com.hrm.common.entity.AttendanceClockLog;
import com.hrm.common.mapper.AttendanceClockLogMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AttendanceClockLogServiceImpl implements AttendanceClockLogService {
    private final AttendanceClockLogMapper attendanceClockLogMapper;

    public AttendanceClockLogServiceImpl(AttendanceClockLogMapper attendanceClockLogMapper) {
        this.attendanceClockLogMapper = attendanceClockLogMapper;
    }

    @Override
    public void insert(AttendanceClockLog attendanceClockLog) {
        attendanceClockLogMapper.insert(attendanceClockLog);
    }

    @Override
    public List<AttendanceClockLog> selectByUserAndDate(Integer userId, LocalDateTime startTime, LocalDateTime endTime) {
        return attendanceClockLogMapper.selectByUserAndDate(userId, startTime, endTime);
    }
}