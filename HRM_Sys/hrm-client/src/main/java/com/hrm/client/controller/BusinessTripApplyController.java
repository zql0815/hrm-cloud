package com.hrm.client.controller;

import com.hrm.client.service.BusinessTripApplyService;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.BusinessTripApply;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/trip")
public class BusinessTripApplyController {
    private final BusinessTripApplyService businessTripApplyService;

    public BusinessTripApplyController(BusinessTripApplyService businessTripApplyService) {
        this.businessTripApplyService = businessTripApplyService;
    }

    @PostMapping("/apply")
    public ResponseResult<Void> apply(@RequestBody BusinessTripApply businessTripApply) {
        businessTripApplyService.insert(businessTripApply);
        return ResponseResult.success(null);
    }

    @PutMapping("/reedit")
    public ResponseResult<Void> edit(@RequestBody BusinessTripApply businessTripApply) {
        businessTripApplyService.edit(businessTripApply);
        return ResponseResult.success(null);
    }

    @DeleteMapping("/{id}")
    public ResponseResult<Void> delete(@PathVariable Long id) {
        businessTripApplyService.remove(id);
        return ResponseResult.success(null);
    }

    @GetMapping("/{id}")
    public ResponseResult<BusinessTripApply> getById(@PathVariable Long id) {
        return ResponseResult.success(businessTripApplyService.getById(id));
    }

    @GetMapping("/mine")
    public ResponseResult<List<BusinessTripApply>> getMine(@RequestParam Long userId) {
        return ResponseResult.success(businessTripApplyService.getMine(userId));
    }

    @GetMapping("/all")
    public ResponseResult<List<BusinessTripApply>> getAll() {
        return ResponseResult.success(businessTripApplyService.getAll());
    }

    @PutMapping("/audit")
    public ResponseResult<Void> audit(@RequestParam Long id,
                                      @RequestParam String auditStatus,
                                      @RequestParam(required = false) Long auditorId) {
        businessTripApplyService.updateAuditStatus(id, auditStatus, auditorId);
        return ResponseResult.success(null);
    }
}