package com.hrm.client.controller;

import com.hrm.client.service.SysUserRoleService;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.SysUserRole;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/system/userRole")
public class SysUserRoleController {

    private final SysUserRoleService sysUserRoleService;

    public SysUserRoleController(SysUserRoleService sysUserRoleService) {
        this.sysUserRoleService = sysUserRoleService;
    }

    @PostMapping
    public ResponseResult<Void> add(@RequestBody SysUserRole sysUserRole) {
        sysUserRoleService.add(sysUserRole);
        return ResponseResult.success(null);
    }
}