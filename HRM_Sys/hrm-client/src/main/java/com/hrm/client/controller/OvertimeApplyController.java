package com.hrm.client.controller;

import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.OvertimeApply;
import com.hrm.client.service.OvertimeApplyService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/overtime")
public class OvertimeApplyController {
    private final OvertimeApplyService overtimeApplyService;

    public OvertimeApplyController(OvertimeApplyService overtimeApplyService) {
        this.overtimeApplyService = overtimeApplyService;
    }

    @PostMapping("/cancel")
    public ResponseResult delete(@RequestBody OvertimeApply overtimeApply) {
        overtimeApplyService.deleteById(overtimeApply.getId());
        return ResponseResult.success(null);
    }

    @GetMapping("/self/list")
    public ResponseResult getMine(@RequestParam Integer userId) {
        List<OvertimeApply> overtimeApplies = overtimeApplyService.getMine(userId);
        return ResponseResult.success(overtimeApplies);
    }

    @GetMapping("/all/list")
    public ResponseResult getAll() {
        List<OvertimeApply> overtimeApplies = overtimeApplyService.getAll();
        return ResponseResult.success(overtimeApplies);
    }

    @GetMapping("/{id}")
    public ResponseResult getById(@PathVariable Integer id) {
        OvertimeApply overtimeApply = overtimeApplyService.getById(id);
        return ResponseResult.success(overtimeApply);
    }

    private String validateOvertime(OvertimeApply oa) {
        if (oa.getStartTime() == null || oa.getEndTime() == null) {
            return "请填写加班起止时间";
        }
        return null;
    }

    @PutMapping("/reedit")
    public ResponseResult edit(@RequestBody OvertimeApply overtimeApply) {
        String err = validateOvertime(overtimeApply);
        if (err != null) return ResponseResult.failure(err);
        overtimeApplyService.edit(overtimeApply);
        return ResponseResult.success(null);
    }

    @PostMapping("/apply")
    public ResponseResult add(@RequestBody OvertimeApply overtimeApply) {
        String err = validateOvertime(overtimeApply);
        if (err != null) return ResponseResult.failure(err);
        try {
            overtimeApplyService.add(overtimeApply);
        } catch (IllegalStateException e) {
            return ResponseResult.failure(e.getMessage());
        }
        return ResponseResult.success(null);
    }
}