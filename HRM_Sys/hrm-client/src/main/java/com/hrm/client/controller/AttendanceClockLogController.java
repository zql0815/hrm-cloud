package com.hrm.client.controller;


import com.hrm.client.service.AttendanceClockLogService;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.AttendanceClockLog;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@RestController
@RequestMapping("/attendanceClockLog")
public class AttendanceClockLogController {
    private final AttendanceClockLogService attendanceClockLogService;

    public AttendanceClockLogController(AttendanceClockLogService attendanceClockLogService) {
        this.attendanceClockLogService = attendanceClockLogService;
    }

    @PostMapping
    public ResponseResult<Void> add(@RequestBody AttendanceClockLog attendanceClockLog) {
        attendanceClockLogService.insert(attendanceClockLog);
        return ResponseResult.success(null);
    }

    /**
     * 查询某用户某天的打卡记录
     * GET /attendanceClockLog/list?userId=1&date=2026-11-27
     */
    @GetMapping("/list")
    public ResponseResult<List<AttendanceClockLog>> list(@RequestParam Integer userId,
                                                          @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate date) {
        LocalDateTime startTime = date.atStartOfDay();
        LocalDateTime endTime = date.plusDays(1).atStartOfDay();
        return ResponseResult.success(attendanceClockLogService.selectByUserAndDate(userId, startTime, endTime));
    }

}