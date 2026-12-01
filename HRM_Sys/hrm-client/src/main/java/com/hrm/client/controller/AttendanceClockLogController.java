package com.hrm.client.controller;

import com.hrm.client.service.AttendanceClockLogService;
import com.hrm.client.service.AttendanceService;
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

    public AttendanceClockLogController(AttendanceClockLogService attendanceClockLogService,
                                        AttendanceService attendanceService) {
        this.attendanceClockLogService = attendanceClockLogService;
        this.attendanceService = attendanceService;
    }

    @PostMapping
    public ResponseResult<Void> add(@RequestBody AttendanceClockLog attendanceClockLog) {
        attendanceClockLogService.insert(attendanceClockLog);
        LocalDate clockDate = attendanceClockLog.getClockTime() != null
                ? attendanceClockLog.getClockTime().toLocalDate()
                : LocalDate.now();
        if (attendanceClockLog.getUserId() != null) {
            attendanceService.recalcForUserAndDate(attendanceClockLog.getUserId(), clockDate);
        }
        return ResponseResult.success(null);
    }

    @GetMapping("/list")
    public ResponseResult<List<AttendanceClockLog>> list(@RequestParam Long userId,
                                                          @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate date) {
        LocalDateTime startTime = date.atStartOfDay();
        LocalDateTime endTime = date.plusDays(1).atStartOfDay();
        return ResponseResult.success(attendanceClockLogService.selectByUserAndDate(userId, startTime, endTime));
    }
}