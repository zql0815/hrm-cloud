package com.hrm.admin.controller;

import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.LeaveApply;
import com.hrm.common.mapper.LeaveApplyMapper;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/admin/leave")
public class AdminLeaveApplyController {

    private final LeaveApplyMapper mapper;

    public AdminLeaveApplyController(LeaveApplyMapper mapper) {
        this.mapper = mapper;
    }

    @GetMapping("/list")
    public ResponseResult<List<LeaveApply>> list() {
        return ResponseResult.success(mapper.selectAll());
    }

    @GetMapping("/{id}")
    public ResponseResult<LeaveApply> getById(@PathVariable Integer id) {
        return ResponseResult.success(mapper.selectById(id));
    }
}