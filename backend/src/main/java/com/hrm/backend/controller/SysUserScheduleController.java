package com.hrm.backend.controller;

import com.github.pagehelper.PageInfo;
import com.hrm.backend.dto.ResponseResult;
import com.hrm.backend.entity.SysUser;
import com.hrm.backend.service.SysUserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/system/userSchedule")
public class SysUserScheduleController {

    private final SysUserService sysUserService;

    public SysUserScheduleController(SysUserService sysUserService) {
        this.sysUserService = sysUserService;
    }

    @GetMapping("/list")
    public ResponseResult<PageInfo<SysUser>> list(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        PageInfo<SysUser> pageInfo = sysUserService.page(pageNum, pageSize);
        return ResponseResult.success(pageInfo);
    }
}