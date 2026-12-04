package com.hrm.admin.controller;

import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.ClockRepairApply;
import com.hrm.common.mapper.ClockRepairApplyMapper;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/admin/clock")
public class AdminClockRepairApplyController {

    private final ClockRepairApplyMapper mapper;

    public AdminClockRepairApplyController(ClockRepairApplyMapper mapper) {
        this.mapper = mapper;
    }

    @GetMapping("/list")
    public ResponseResult<List<ClockRepairApply>> list() {
        return ResponseResult.success(mapper.selectAll());
    }

    @GetMapping("/{id}")
    public ResponseResult<ClockRepairApply> getById(@PathVariable Long id) {
        return ResponseResult.success(mapper.selectById(id));
    }
}