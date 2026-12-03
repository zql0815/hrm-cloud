package com.hrm.client.controller;

import com.hrm.client.service.BusinessTripApplyService;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.BusinessTripApply;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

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

    @GetMapping("/all/list")
    public ResponseResult<Map<String, Object>> pageAll(@RequestParam(defaultValue = "1") int pageNum,
                                                       @RequestParam(defaultValue = "10") int pageSize) {
        List<BusinessTripApply> all = businessTripApplyService.getAll();
        int total = all.size();
        int from = Math.max(0, (pageNum - 1) * pageSize);
        int to = Math.min(total, from + pageSize);
        Map<String, Object> result = new HashMap<>();
        result.put("list", from >= total ? List.of() : all.subList(from, to));
        result.put("total", total);
        return ResponseResult.success(result);
    }

    @PutMapping("/audit")
    public ResponseResult<Void> audit(@RequestParam Long id,
                                      @RequestParam String auditStatus,
                                      @RequestParam(required = false) Long auditorId) {
        businessTripApplyService.updateAuditStatus(id, auditStatus, auditorId);
        return ResponseResult.success(null);
    }
}