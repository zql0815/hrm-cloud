package com.hrm.client.controller;

import com.hrm.client.service.ClockRepairApplyService;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.AttendanceClockLog;
import com.hrm.common.entity.BusinessTripApply;
import com.hrm.common.entity.ClockRepairApply;
import com.hrm.common.entity.LeaveApply;
import com.hrm.common.mapper.AttendanceClockLogMapper;
import com.hrm.common.mapper.BusinessTripApplyMapper;
import com.hrm.common.mapper.ClockRepairApplyMapper;
import com.hrm.common.mapper.LeaveApplyMapper;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@RestController
@RequestMapping("/clockRepairApply")
public class ClockRepairApplyController {

    private static final LocalTime[][] SLOTS = {
            {LocalTime.of(9, 0),  LocalTime.of(12, 0), LocalTime.of(13, 30), LocalTime.of(18, 0)},
            {LocalTime.of(9, 0),  LocalTime.of(12, 0), LocalTime.of(13, 30), LocalTime.of(18, 0)}
    };

    private final ClockRepairApplyService clockRepairApplyService;
    private final ClockRepairApplyMapper clockRepairApplyMapper;
    private final AttendanceClockLogMapper attendanceClockLogMapper;
    private final LeaveApplyMapper leaveApplyMapper;
    private final BusinessTripApplyMapper businessTripApplyMapper;

    public ClockRepairApplyController(ClockRepairApplyService clockRepairApplyService,
                                      ClockRepairApplyMapper clockRepairApplyMapper,
                                      AttendanceClockLogMapper attendanceClockLogMapper,
                                      LeaveApplyMapper leaveApplyMapper,
                                      BusinessTripApplyMapper businessTripApplyMapper) {
        this.clockRepairApplyService = clockRepairApplyService;
        this.clockRepairApplyMapper = clockRepairApplyMapper;
        this.attendanceClockLogMapper = attendanceClockLogMapper;
        this.leaveApplyMapper = leaveApplyMapper;
        this.businessTripApplyMapper = businessTripApplyMapper;
    }

    private String validate(ClockRepairApply cra) {
        LocalDate today = LocalDate.now();
        LocalDate targetDate = cra.getTargetClockTime() == null ? null : cra.getTargetClockTime().toLocalDate();
        LocalDate earliestAllowed = today.minusDays(2);

        if (cra.getTitle() == null || cra.getTitle().trim().isEmpty()) return "请填写申请标题";
        if (cra.getReason() == null || cra.getReason().trim().isEmpty()) return "请填写补卡原因";
        if (cra.getTargetClockTime() == null) return "请选择补卡时段";
        if (targetDate.isAfter(today)) return "补卡申请不能选择未来日期";
        if (targetDate.isBefore(earliestAllowed)) return "补卡申请仅限最近三天（今天、昨天、前天）";

        LocalTime targetLocalTime = cra.getTargetClockTime().toLocalTime();
        String matchedType = null;
        LocalTime[] allSlots = SLOTS[0];
        String[] allTypes = {"IN", "OUT", "IN", "OUT"};
        String[] labels = {"上班打卡 09:00", "午休下班 12:00", "午休上班 13:30", "下班打卡 18:00"};
        for (int i = 0; i < allSlots.length; i++) {
            if (allSlots[i].equals(targetLocalTime)) {
                matchedType = allTypes[i];
                break;
            }
        }
        if (matchedType == null) {
            StringBuilder sb = new StringBuilder("补卡时间必须是：");
            for (String l : labels) sb.append(l).append(" / ");
            return sb.substring(0, sb.length() - 3);
        }
        cra.setClockType(matchedType);

        if (targetDate.equals(today)) {
            LocalTime now = LocalTime.now();
            if (targetLocalTime.isAfter(now)) {
                return "不能补今天未来的时段";
            }
        }

        if (cra.getUserId() != null) {
            LeaveApply leave = leaveApplyMapper.selectApprovedByUserAndDate(cra.getUserId(), targetDate);
            if (leave != null) {
                return targetDate + " 当天为已通过的请假状态（" + leave.getLeaveType() + "），无需补卡";
            }
            BusinessTripApply trip = businessTripApplyMapper.selectApprovedByUserAndDate(cra.getUserId(), targetDate);
            if (trip != null) {
                return targetDate + " 当天为已通过的出差状态，无需补卡";
            }

            LocalDateTime dayStart = targetDate.atStartOfDay();
            LocalDateTime dayEnd = targetDate.atTime(LocalTime.MAX);
            List<AttendanceClockLog> logs = attendanceClockLogMapper.selectByUserAndDate(cra.getUserId(), dayStart, dayEnd);

            List<ClockRepairApply> dup = clockRepairApplyMapper.selectExistingSameTargetTime(
                    cra.getUserId(), cra.getTargetClockTime(), cra.getId());
            if (dup != null && !dup.isEmpty()) {
                ClockRepairApply exist = dup.get(0);
                if ("pending".equalsIgnoreCase(exist.getAuditStatus())) {
                    return "该时段已有一条补卡申请正在审批中，请勿重复提交";
                }
                if ("approved".equalsIgnoreCase(exist.getAuditStatus())) {
                    return "该时段补卡申请已通过，无需再次提交";
                }
            }

            for (AttendanceClockLog log : logs) {
                if (!matchedType.equalsIgnoreCase(log.getClockType())) continue;
                LocalTime logTime = log.getClockTime() == null ? null : log.getClockTime().toLocalTime();
                if (logTime == null) continue;
                long diffMinutes = java.time.Duration.between(targetLocalTime, logTime).toMinutes();
                if (Math.abs(diffMinutes) <= 120) {
                    return "该时段已打过" + ("IN".equals(matchedType) ? "上班" : "下班") + "卡，无需补卡";
                }
            }
        }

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
        if (clockRepairApply.getId() == null) return ResponseResult.failure("参数错误");
        ClockRepairApply existing = clockRepairApplyService.getById(clockRepairApply.getId());
        if (existing == null) return ResponseResult.failure("申请不存在");
        String st = existing.getAuditStatus() == null ? "" : existing.getAuditStatus().toLowerCase();
        if (!"pending".equals(st)) return ResponseResult.failure("只有审批中的申请可以修改");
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

    @PostMapping("/cancel/{id}")
    public ResponseResult<Void> cancel(@PathVariable("id") Long id) {
        ClockRepairApply existing = clockRepairApplyService.getById(id);
        if (existing == null) return ResponseResult.failure("申请不存在");
        String st = existing.getAuditStatus() == null ? "" : existing.getAuditStatus().toLowerCase();
        if ("cancelled".equals(st)) return ResponseResult.failure("申请已撤销");
        if ("rejected".equals(st)) return ResponseResult.failure("已驳回的申请不能撤销");
        clockRepairApplyService.cancel(id);
        return ResponseResult.success(null);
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