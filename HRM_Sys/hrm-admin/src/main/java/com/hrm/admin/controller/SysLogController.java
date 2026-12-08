package com.hrm.admin.controller;

import com.github.pagehelper.PageInfo;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.dto.SysLogQueryDTO;
import com.hrm.common.entity.SysLog;
import com.hrm.common.service.SysLogService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/system/log")
public class SysLogController {

    private final SysLogService sysLogService;

    public SysLogController(SysLogService sysLogService) {
        this.sysLogService = sysLogService;
    }

    @GetMapping("/list")
    public ResponseResult<PageInfo<SysLog>> list(SysLogQueryDTO query) {
        return ResponseResult.success(sysLogService.page(query));
    }
}