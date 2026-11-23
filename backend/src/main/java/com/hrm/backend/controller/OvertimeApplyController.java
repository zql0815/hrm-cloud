package com.hrm.backend.controller;

import com.hrm.backend.dto.ResponseResult;
import com.hrm.backend.entity.OvertimeApply;
import com.hrm.backend.service.OvertimeApplyService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/overtime")
public class OvertimeApplyController {
    private final OvertimeApplyService overtimeApplyService;

    public OvertimeApplyController(OvertimeApplyService overtimeApplyService) {
        this.overtimeApplyService = overtimeApplyService;
    }

    @PutMapping("/reedit")
    public ResponseResult edit(@RequestBody OvertimeApply overtimeApply) {
        overtimeApplyService.edit(overtimeApply);
        return ResponseResult.success(null);
    }

    @PostMapping("/apply")
    public ResponseResult add(@RequestBody OvertimeApply overtimeApply) {
        overtimeApplyService.add(overtimeApply);
        return ResponseResult.success(null);
    }
}