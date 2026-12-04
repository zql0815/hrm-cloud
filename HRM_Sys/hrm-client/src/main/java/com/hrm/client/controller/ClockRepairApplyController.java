package com.hrm.client.controller;

import com.hrm.client.service.ClockRepairApplyService;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.ClockRepairApply;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/clockRepairApply")
public class ClockRepairApplyController {
    private final ClockRepairApplyService clockRepairApplyService;

    public ClockRepairApplyController(ClockRepairApplyService clockRepairApplyService) {
        this.clockRepairApplyService = clockRepairApplyService;
    }

    @PostMapping("/apply")
    public ResponseResult<Void> apply(@RequestBody ClockRepairApply clockRepairApply) {
        clockRepairApplyService.add(clockRepairApply);
        return ResponseResult.success(null);
    }

    @PutMapping("/reedit")
    public ResponseResult<Void> edit(@RequestBody ClockRepairApply clockRepairApply) {
        clockRepairApplyService.edit(clockRepairApply);
        return ResponseResult.success(null);
    }

    @GetMapping("/{id}")
    public ResponseResult<ClockRepairApply> getById(@PathVariable("id") Long id) {
        return ResponseResult.success(clockRepairApplyService.getById(id));
    }

    @GetMapping("/mine")
    public ResponseResult<List<ClockRepairApply>> getMine(@RequestParam("userId") Long userId) {
        return ResponseResult.success(clockRepairApplyService.getMine(userId));
    }

    @GetMapping("/all")
    public ResponseResult<List<ClockRepairApply>> getAll() {
        return ResponseResult.success(clockRepairApplyService.getAll());
    }

    @PutMapping("/audit")
    public ResponseResult<Void> audit(@RequestParam("id") Long id,
                                      @RequestParam("auditStatus") String auditStatus,
                                      @RequestParam(value = "auditorId", required = false) Long auditorId,
                                      @RequestParam(value = "transferTo", required = false) Long transferTo) {
        if (transferTo != null) {
            clockRepairApplyService.transfer(id, auditorId, transferTo);
        } else {
            clockRepairApplyService.updateAuditStatus(id, auditStatus, auditorId);
        }
        return ResponseResult.success(null);
    }
}