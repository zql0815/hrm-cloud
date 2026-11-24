package com.hrm.backend.controller;

import com.hrm.backend.dto.ResponseResult;
import com.hrm.backend.entity.OvertimeApply;
import com.hrm.backend.service.OvertimeApplyService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/overtime")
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