package com.hrm.backend.controller;

import com.github.pagehelper.PageInfo;
import com.hrm.backend.dto.ResponseResult;
import com.hrm.backend.entity.SysUser;
import com.hrm.backend.service.SysUserService;
import org.springframework.web.bind.annotation.*;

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

    @GetMapping("/list")
    public ResponseResult<PageInfo<SysUser>> list(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        PageInfo<SysUser> pageInfo = sysUserService.page(pageNum, pageSize);
        return ResponseResult.success(pageInfo);
    }
}