package com.hrm.backend.controller;

import com.hrm.backend.dto.ResponseResult;
import com.hrm.backend.entity.OvertimeApply;
import com.hrm.backend.service.OvertimeApplyService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/overtime")
public class OvertimeApplyController {
    private final OvertimeApplyService overtimeApplyService;

    public OvertimeApplyController(OvertimeApplyService overtimeApplyService) {
        this.overtimeApplyService = overtimeApplyService;
    }

    @PostMapping("/apply")
    public ResponseResult insert(@RequestBody OvertimeApply overtimeApply) {
        overtimeApplyService.insert(overtimeApply);
        return ResponseResult.success(null);
    }
}