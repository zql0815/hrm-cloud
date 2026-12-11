package com.hrm.client.controller;

import com.hrm.client.service.SysPostService;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.SysPost;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/system/post")
public class SysPostController {

    private final SysPostService sysPostService;

    public SysPostController(SysPostService sysPostService) {
        this.sysPostService = sysPostService;
    }

    @GetMapping("/list")
    public ResponseResult<List<SysPost>> list() {
        return ResponseResult.success(sysPostService.getAll());
    }

    @GetMapping("/byDept")
    public ResponseResult<List<SysPost>> byDept(@RequestParam(required = false) Long deptId) {
        if (deptId == null) {
            return ResponseResult.success(sysPostService.getAll());
        }
        return ResponseResult.success(sysPostService.getByDeptId(deptId));
    }
}