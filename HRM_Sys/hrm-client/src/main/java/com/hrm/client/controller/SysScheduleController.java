package com.hrm.client.controller;

import com.hrm.client.service.SysScheduleService;
import com.hrm.common.entity.SysSchedule;
import com.hrm.common.dto.ResponseResult;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/sysSchedule")
public class SysScheduleController {

    private final SysScheduleService sysScheduleService;

    public SysScheduleController(SysScheduleService sysScheduleService) {
        this.sysScheduleService = sysScheduleService;
    }

    @GetMapping("/{id}")
    public ResponseResult<SysSchedule> getById(@PathVariable Long id) {
        return ResponseResult.success(sysScheduleService.selectById(id));
    }
}