package com.hrm.admin.controller;

import com.github.pagehelper.PageInfo;
import com.hrm.admin.service.SysScheduleService;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.SysSchedule;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/system/schedule")
public class AdminSysScheduleController {

    private final SysScheduleService sysScheduleService;

    public AdminSysScheduleController(SysScheduleService sysScheduleService) {
        this.sysScheduleService = sysScheduleService;
    }

    @GetMapping("/list")
    public ResponseResult<PageInfo<SysSchedule>> list(
            @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize,
            @RequestParam(value = "scheduleName", required = false) String scheduleName) {
        return ResponseResult.success(sysScheduleService.pageSchedules(pageNum, pageSize, scheduleName));
    }

    @GetMapping("/all")
    public ResponseResult<List<SysSchedule>> all() {
        return ResponseResult.success(sysScheduleService.listSchedules());
    }

    @GetMapping("/{id}")
    public ResponseResult<SysSchedule> getById(@PathVariable("id") Long id) {
        return ResponseResult.success(sysScheduleService.getById(id));
    }

    @PostMapping
    public ResponseResult<Void> add(@RequestBody SysSchedule schedule) {
        sysScheduleService.add(schedule);
        return ResponseResult.success(null);
    }

    @PutMapping
    public ResponseResult<Void> update(@RequestBody SysSchedule schedule) {
        sysScheduleService.update(schedule);
        return ResponseResult.success(null);
    }

    @DeleteMapping("/{id}")
    public ResponseResult<Void> delete(@PathVariable("id") Long id) {
        sysScheduleService.delete(id);
        return ResponseResult.success(null);
    }
}