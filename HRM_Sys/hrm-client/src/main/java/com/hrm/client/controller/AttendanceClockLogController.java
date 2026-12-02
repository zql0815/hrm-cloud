package com.hrm.client.controller;

import org.springframework.jdbc.core.JdbcTemplate;
import com.hrm.client.service.AttendanceService;
import com.hrm.client.service.AttendanceClockLogService;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.AttendanceClockLog;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

import java.util.List;

@RestController
@RequestMapping("/attendanceClockLog")
public class AttendanceClockLogController {
    private final AttendanceClockLogService attendanceClockLogService;
    private final AttendanceService attendanceService;
    private final JdbcTemplate jdbcTemplate;

    public AttendanceClockLogController(AttendanceClockLogService attendanceClockLogService, JdbcTemplate jdbcTemplate,AttendanceService attendanceService) {
        this.attendanceClockLogService = attendanceClockLogService;
        this.jdbcTemplate = jdbcTemplate;
        this.attendanceService = attendanceService;
    }

    @PostMapping("/clock")
    public ResponseResult<Void> clock(@RequestBody AttendanceClockLog attendanceClockLog) {
        attendanceClockLogService.clockIn(attendanceClockLog);
        return ResponseResult.success(null);
    }

    @PostMapping
    public ResponseResult<Void> add(@RequestBody AttendanceClockLog attendanceClockLog) {
        //attendanceClockLogService.insert(attendanceClockLog);
        LocalDate clockDate = attendanceClockLog.getClockTime() != null
                ? attendanceClockLog.getClockTime().toLocalDate()
                : LocalDate.now();
        if (attendanceClockLog.getUserId() != null) {
            attendanceService.recalcForUserAndDate(attendanceClockLog.getUserId(), clockDate);
        }
        return ResponseResult.success(null);
    }


    /**
     * 查询某用户某天的打卡记录
     * GET /attendanceClockLog/list?userId=1&date=2026-11-27
     */
    @GetMapping("/list")
    public ResponseResult<List<AttendanceClockLog>> list(@RequestParam Long userId,
                                                          @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate date) {
        LocalDateTime startTime = date.atStartOfDay();
        LocalDateTime endTime = date.plusDays(1).atStartOfDay();
        return ResponseResult.success(attendanceClockLogService.selectByUserAndDate(userId, startTime, endTime));
    }


    @GetMapping("/cleanToday")
    public ResponseResult<Void> cleanToday(@RequestParam Long userId,
                                           @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate date) {
        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end = date.plusDays(1).atStartOfDay();
        jdbcTemplate.update(
                "DELETE FROM attendance_clock_log WHERE user_id = ? AND clock_time BETWEEN ? AND ?",
                userId, start, end);
        jdbcTemplate.update(
                "DELETE FROM attendance WHERE user_id = ? AND clock_date = ?",
                userId, date);
        return ResponseResult.success(null);
    }
}