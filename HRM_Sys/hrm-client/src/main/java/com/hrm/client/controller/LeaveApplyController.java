package com.hrm.client.controller;

import com.hrm.client.service.LeaveApplyService;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.LeaveApply;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/leaveApply")
public class LeaveApplyController {
    private final LeaveApplyService leaveApplyService;

    public LeaveApplyController(LeaveApplyService leaveApplyService) {
        this.leaveApplyService = leaveApplyService;
    }

    @PostMapping("/apply")
    public ResponseResult<Void> apply(@RequestBody LeaveApply leaveApply) {
        try {
            leaveApplyService.add(leaveApply);
        } catch (RuntimeException e) {
            return ResponseResult.failure(e.getMessage());
        }
        return ResponseResult.success(null);
    }

    @PutMapping("/reedit")
    public ResponseResult<Void> edit(@RequestBody LeaveApply leaveApply) {
        try {
            leaveApplyService.edit(leaveApply);
        } catch (RuntimeException e) {
            return ResponseResult.failure(e.getMessage());
        }
        return ResponseResult.success(null);
    }

    @GetMapping("/{id}")
    public ResponseResult<LeaveApply> getById(@PathVariable("id") Integer id) {
        return ResponseResult.success(leaveApplyService.getById(id));
    }

    @GetMapping("/mine")
    public ResponseResult<List<LeaveApply>> getMine(@RequestParam("userId") Integer userId) {
        return ResponseResult.success(leaveApplyService.getMine(userId));
    }

    @GetMapping("/all")
    public ResponseResult<List<LeaveApply>> getAll() {
        return ResponseResult.success(leaveApplyService.getAll());
    }

    @PutMapping("/audit")
    public ResponseResult<Void> audit(@RequestParam("id") Integer id,
                                      @RequestParam("status") String status,
                                      @RequestParam(value = "rejectReason", required = false) String rejectReason,
                                      @RequestParam(value = "auditorId", required = false) Integer auditorId) {
        try {
            leaveApplyService.updateAuditStatus(id, status, rejectReason, auditorId);
        } catch (RuntimeException e) {
            return ResponseResult.failure(e.getMessage());
        }
        return ResponseResult.success(null);
    }

    @PostMapping("/cancel/{id}")
    public ResponseResult<Void> cancel(@PathVariable("id") Integer id) {
        try {
            leaveApplyService.cancel(id);
        } catch (RuntimeException e) {
            return ResponseResult.failure(e.getMessage());
        }
        return ResponseResult.success(null);
    }

    @PutMapping("/cert")
    public ResponseResult<Void> updateCert(@RequestParam("id") Integer id,
                                          @RequestParam("medicalCertUrl") String medicalCertUrl) {
        try {
            leaveApplyService.updateCert(id, medicalCertUrl);
        } catch (RuntimeException e) {
            return ResponseResult.failure(e.getMessage());
        }
        return ResponseResult.success(null);
    }
}