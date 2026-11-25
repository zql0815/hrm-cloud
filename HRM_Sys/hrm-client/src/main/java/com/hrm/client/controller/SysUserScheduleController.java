package com.hrm.client.controller;

import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.SysUserSchedule;
import com.hrm.client.service.SysUserScheduleService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/system/userSchedule")
public class SysUserScheduleController {

    private final SysUserScheduleService sysUserScheduleService;

    public SysUserScheduleController(SysUserScheduleService sysUserScheduleService) {
        this.sysUserScheduleService = sysUserScheduleService;
    }

    @PostMapping
    public ResponseResult<Void> add(@RequestBody SysUserSchedule sysUserSchedule) {
        sysUserScheduleService.add(sysUserSchedule);
        return ResponseResult.success(null);
    }
}