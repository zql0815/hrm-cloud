package com.hrm.client.controller;

import com.hrm.client.service.ClockRepairApplyService;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.ClockRepairApply;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@RestController
@RequestMapping("/clockRepairApply")
public class ClockRepairApplyController {
    private final ClockRepairApplyService clockRepairApplyService;

    public ClockRepairApplyController(ClockRepairApplyService clockRepairApplyService) {
        this.clockRepairApplyService = clockRepairApplyService;
    }

    private String validate(ClockRepairApply cra) {
        LocalDate today = LocalDate.now();
        if (cra.getTargetClockTime() == null) return "请填写补卡时间";
        if (!cra.getTargetClockTime().toLocalDate().equals(today)) return "补卡申请仅限当天提交，过了凌晨12点便不可再提交";
        String type = cra.getClockType() == null ? "IN" : cra.getClockType().toUpperCase();
        LocalDateTime fixed = type.equals("OUT")
                ? LocalDateTime.of(today, LocalTime.of(18, 0))
                : LocalDateTime.of(today, LocalTime.of(9, 0));
        if (!cra.getTargetClockTime().equals(fixed)) return type.equals("OUT") ? "下班补卡时间固定为 18:00" : "上班补卡时间固定为 09:00";
        return null;
    }

    @PostMapping("/apply")
    public ResponseResult<Void> apply(@RequestBody ClockRepairApply clockRepairApply) {
        String err = validate(clockRepairApply);
        if (err != null) return ResponseResult.failure(err);
        clockRepairApplyService.add(clockRepairApply);
        return ResponseResult.success(null);
    }

    @PutMapping("/reedit")
    public ResponseResult<Void> edit(@RequestBody ClockRepairApply clockRepairApply) {
        String err = validate(clockRepairApply);
        if (err != null) return ResponseResult.failure(err);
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