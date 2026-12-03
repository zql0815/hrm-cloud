package com.hrm.admin.controller;

import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.BusinessTripApply;
import com.hrm.common.mapper.BusinessTripApplyMapper;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/admin/trip")
public class AdminBusinessTripApplyController {

    private final BusinessTripApplyMapper mapper;

    public AdminBusinessTripApplyController(BusinessTripApplyMapper mapper) {
        this.mapper = mapper;
    }

    @GetMapping("/list")
    public ResponseResult<List<BusinessTripApply>> list() {
        return ResponseResult.success(mapper.selectAll());
    }

    @GetMapping("/{id}")
    public ResponseResult<BusinessTripApply> getById(@PathVariable Long id) {
        return ResponseResult.success(mapper.selectById(id));
    }
}