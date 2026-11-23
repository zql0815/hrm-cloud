package com.hrm.backend.controller;

import com.hrm.backend.dto.ResponseResult;
import com.hrm.backend.entity.SysUser;
import com.hrm.backend.service.SysUserService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/system/user")
public class SysUserController {
    private final SysUserService sysUserService;

    public SysUserController(SysUserService sysUserService) {
        this.sysUserService = sysUserService;
    }

    @PostMapping("/add")
    public ResponseResult add(@RequestBody SysUser sysUser) {
        sysUserService.add(sysUser);
        return ResponseResult.success(null);
    }
}
