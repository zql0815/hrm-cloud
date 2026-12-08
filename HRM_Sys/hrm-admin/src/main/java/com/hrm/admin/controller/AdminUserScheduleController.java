package com.hrm.admin.controller;

import com.github.pagehelper.PageInfo;
import com.hrm.admin.service.SysUserScheduleService;
import com.hrm.common.dto.BatchScheduleDTO;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.SysUserSchedule;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/system/userSchedule")
public class AdminUserScheduleController {

    private final SysUserScheduleService sysUserScheduleService;

    public AdminUserScheduleController(SysUserScheduleService sysUserScheduleService) {
        this.sysUserScheduleService = sysUserScheduleService;
    }

    @GetMapping("/list")
    public ResponseResult<PageInfo<SysUserSchedule>> list(
            @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize,
            @RequestParam(value = "userId", required = false) Integer userId,
            @RequestParam(value = "deptId", required = false) Long deptId,
            @RequestParam(value = "scheduleId", required = false) Long scheduleId) {
        return ResponseResult.success(sysUserScheduleService.pageUserSchedules(
                pageNum, pageSize, userId, deptId, scheduleId));
    }

    @GetMapping("/user/{userId}")
    public ResponseResult<List<SysUserSchedule>> listByUserId(@PathVariable("userId") Integer userId) {
        return ResponseResult.success(sysUserScheduleService.listByUserId(userId));
    }

    @GetMapping("/range")
    public ResponseResult<List<SysUserSchedule>> selectByUserAndDateRange(
            @RequestParam("userId") Integer userId,
            @RequestParam("startDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam("endDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseResult.success(sysUserScheduleService.selectByUserAndDateRange(userId, startDate, endDate));
    }

    @GetMapping("/{id}")
    public ResponseResult<SysUserSchedule> getById(@PathVariable("id") Long id) {
        return ResponseResult.success(sysUserScheduleService.getById(id));
    }

    @PostMapping
    public ResponseResult<Void> add(@RequestBody SysUserSchedule sysUserSchedule) {
        sysUserScheduleService.add(sysUserSchedule);
        return ResponseResult.success(null);
    }

    @PostMapping("/batch")
    public ResponseResult<Void> batchAdd(@RequestBody BatchScheduleDTO dto) {
        sysUserScheduleService.batchAdd(dto);
        return ResponseResult.success(null);
    }

    @PutMapping
    public ResponseResult<Void> update(@RequestBody SysUserSchedule sysUserSchedule) {
        sysUserScheduleService.update(sysUserSchedule);
        return ResponseResult.success(null);
    }

    @DeleteMapping("/{id}")
    public ResponseResult<Void> delete(@PathVariable("id") Long id) {
        sysUserScheduleService.delete(id);
        return ResponseResult.success(null);
    }
}