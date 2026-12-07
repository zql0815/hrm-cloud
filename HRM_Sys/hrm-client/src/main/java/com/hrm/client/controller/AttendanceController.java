package com.hrm.client.controller;

import com.hrm.client.service.AttendanceService;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.Attendance;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/attendance")
public class AttendanceController {

    private final AttendanceService attendanceService;

    public AttendanceController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @PostMapping("/recalc")
    public ResponseResult<Void> recalc(@RequestParam("userId") Long userId,
                                       @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        attendanceService.recalcForUserAndDate(userId, date);
        return ResponseResult.success(null);
    }

    @PostMapping("/recalcRange")
    public ResponseResult<Void> recalcRange(@RequestParam("userId") Long userId,
                                             @RequestParam("start") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
                                             @RequestParam("end") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        attendanceService.recalcRange(userId, start, end);
        return ResponseResult.success(null);
    }

    @GetMapping("/one")
    public ResponseResult<Attendance> getOne(@RequestParam("userId") Long userId,
                                              @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseResult.success(attendanceService.getByUserAndDate(userId, date));
    }

    @GetMapping("/today")
    public ResponseResult<Attendance> getToday(@RequestParam("userId") Long userId) {
        return ResponseResult.success(attendanceService.getByUserAndDate(userId, LocalDate.now()));
    }

    @GetMapping("/range")
    public ResponseResult<List<Attendance>> getRange(@RequestParam("userId") Long userId,
                                                      @RequestParam("start") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
                                                      @RequestParam("end") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        return ResponseResult.success(attendanceService.getByUserAndDateRange(userId, start, end));
    }

    @GetMapping("/summary")
    public ResponseResult<Map<String, Object>> getSummary(@RequestParam("userId") Long userId,
                                                            @RequestParam("start") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
                                                            @RequestParam("end") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        return ResponseResult.success(attendanceService.getMonthlySummary(userId, start, end));
    }
}