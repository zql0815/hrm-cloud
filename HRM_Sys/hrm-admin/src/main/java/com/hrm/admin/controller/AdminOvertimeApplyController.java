package com.hrm.admin.controller;

import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.OvertimeApply;
import com.hrm.common.mapper.OvertimeApplyMapper;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/admin/overtime")
public class AdminOvertimeApplyController {

    private final OvertimeApplyMapper mapper;

    public AdminOvertimeApplyController(OvertimeApplyMapper mapper) {
        this.mapper = mapper;
    }

    @GetMapping("/list")
    public ResponseResult<List<OvertimeApply>> list() {
        return ResponseResult.success(mapper.selectAll());
    }

    @GetMapping("/{id}")
    public ResponseResult<OvertimeApply> getById(@PathVariable Integer id) {
        return ResponseResult.success(mapper.selectById(id));
    }
}