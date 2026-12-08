package com.hrm.client.controller;

import com.hrm.client.service.LeaveApplyService;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.LeaveApply;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@RestController
@RequestMapping("/leaveApply")
public class LeaveApplyController {
    private final LeaveApplyService leaveApplyService;

    public LeaveApplyController(LeaveApplyService leaveApplyService) {
        this.leaveApplyService = leaveApplyService;
    }

    private String validate(LeaveApply la) {
        LocalDate today = LocalDate.now();
        LocalDateTime fixedStart = LocalDateTime.of(today, LocalTime.of(9, 0));
        LocalDateTime fixedEnd = LocalDateTime.of(today, LocalTime.of(18, 0));
        if (la.getStartTime() == null || la.getEndTime() == null) return "请填写请假起止时间";
        if (!la.getStartTime().toLocalDate().equals(today)) return "请假申请仅限当天提交，过了凌晨12点便不可再提交";
        if (!la.getStartTime().equals(fixedStart) || !la.getEndTime().equals(fixedEnd)) return "请假时间固定为 09:00 - 18:00";
        return null;
    }

    @PostMapping("/apply")
    public ResponseResult<Void> apply(@RequestBody LeaveApply leaveApply) {
        String err = validate(leaveApply);
        if (err != null) return ResponseResult.failure(err);
        leaveApplyService.add(leaveApply);
        return ResponseResult.success(null);
    }

    @PutMapping("/reedit")
    public ResponseResult<Void> edit(@RequestBody LeaveApply leaveApply) {
        String err = validate(leaveApply);
        if (err != null) return ResponseResult.failure(err);
        leaveApplyService.edit(leaveApply);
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
                                      @RequestParam(value = "auditorId", required = false) Integer auditorId) {
        leaveApplyService.updateAuditStatus(id, status, auditorId);
        return ResponseResult.success(null);
    }
}