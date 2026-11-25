package com.hrm.client.controller;

import com.hrm.client.service.SysDeptService;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.SysDept;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/system/dept")
public class SysDeptController {
    private final SysDeptService sysDeptService;

    public SysDeptController(SysDeptService sysDeptService) {
        this.sysDeptService = sysDeptService;
    }

    @GetMapping("/all/list")
    public ResponseResult getAll() {
        List<SysDept> depts = sysDeptService.getAll();
        return ResponseResult.success(depts);
    }
}
