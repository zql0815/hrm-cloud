package com.hrm.admin.controller;

import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.ResignationApply;
import com.hrm.common.mapper.ResignationApplyMapper;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/admin/resignation")
public class AdminResignationApplyController {

    private final ResignationApplyMapper mapper;

    public AdminResignationApplyController(ResignationApplyMapper mapper) {
        this.mapper = mapper;
    }

    @GetMapping("/list")
    public ResponseResult<List<ResignationApply>> list() {
        return ResponseResult.success(mapper.selectAll());
    }

    @GetMapping("/{id}")
    public ResponseResult<ResignationApply> getById(@PathVariable Long id) {
        return ResponseResult.success(mapper.selectById(id));
    }
}