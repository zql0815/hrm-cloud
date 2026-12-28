package com.hrm.client.service.impl;

import com.hrm.client.service.AttendanceClockLogService;
import com.hrm.client.service.AttendanceService;
import com.hrm.client.service.ScheduleSlots;
import com.hrm.client.service.SysScheduleService;
import com.hrm.client.service.SysUserScheduleService;
import com.hrm.common.entity.*;
import com.hrm.common.mapper.AttendanceClockLogMapper;
import com.hrm.common.mapper.LeaveApplyMapper;
import com.hrm.common.mapper.BusinessTripApplyMapper;
import com.hrm.common.mapper.OvertimeApplyMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class AttendanceClockLogServiceImpl implements AttendanceClockLogService {

    /* 打卡时间窗不再写死：由 ScheduleSlots 按当前排班的上下班时间动态生成，
       与前端 js/app.js 下发的 slots 保持一致。 */

    @Autowired
    private AttendanceClockLogMapper attendanceClockLogMapper;

    @Autowired
    private SysUserScheduleService sysUserScheduleService;

    @Autowired
    private SysScheduleService sysScheduleService;

    @Autowired
    private AttendanceService attendanceService;

    @Autowired
    private LeaveApplyMapper leaveApplyMapper;

    @Autowired
    private BusinessTripApplyMapper businessTripApplyMapper;

    @Autowired
    private OvertimeApplyMapper overtimeApplyMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public synchronized void clockIn(AttendanceClockLog log) {
        if (log.getClockTime() == null) {
            log.setClockTime(LocalDateTime.now());
        }

        LocalDate date = log.getClockTime().toLocalDate();

        LeaveApply approvedLeave = leaveApplyMapper.selectApprovedByUserAndDate(log.getUserId(), date);
        if (approvedLeave != null) {
            throw new RuntimeException("今日已请" + approvedLeave.getLeaveType() + "（已审批通过），无需打卡");
        }

        BusinessTripApply activeTrip = businessTripApplyMapper.selectActiveByUserAndDate(log.getUserId(), date);
        if (activeTrip != null) {
            String s = "PENDING".equalsIgnoreCase(activeTrip.getAuditStatus()) ? "待审批的" : "已通过的";
            throw new RuntimeException("今日存在" + s + "出差申请（目的地：" + activeTrip.getDestination() + "），暂无需打卡");
        }

        SysUserSchedule userSchedule = sysUserScheduleService.selectByUserAndDate(log.getUserId().intValue(), date);
        SysSchedule schedule = null;
        if (userSchedule != null) {
            schedule = sysScheduleService.selectById(userSchedule.getScheduleId());
        }

        // 当天打卡记录只查一次，后面判断窗口、重算考勤都复用这一份
        List<AttendanceClockLog> todayLogs = new ArrayList<>(attendanceClockLogMapper.selectByUserAndDate(
                log.getUserId(), date.atStartOfDay(), date.plusDays(1).atStartOfDay()));

        String deduced = deduceClockType(log.getUserId(), log.getClockTime(), schedule, log.getClockType(), todayLogs);
        if (deduced == null) {
            throw new RuntimeException("今日已完成全部4次打卡，无需再次打卡");
        }
        log.setClockType(deduced);

        Attendance attend = ensureAttendance(log.getUserId(), date, userSchedule);
        log.setAttendanceId(attend.getId());

        attendanceClockLogMapper.insert(log);
        todayLogs.add(log);

        recalculateAttendance(log.getUserId(), date, approvedLeave, activeTrip, userSchedule, schedule, attend, todayLogs);
    }

    @Override
    public List<AttendanceClockLog> selectByUserAndDate(Long userId, LocalDateTime startTime, LocalDateTime endTime) {
        return attendanceClockLogMapper.selectByUserAndDate(userId, startTime, endTime);
    }

    private Attendance ensureAttendance(Long userId, LocalDate date, SysUserSchedule userSchedule) {
        Attendance exist = attendanceService.getByUserAndDate(userId, date);
        if (exist != null) {
            return exist;
        }
        Attendance a = new Attendance();
        a.setUserId(userId);
        a.setClockDate(date);
        a.setScheduleId(userSchedule != null ? userSchedule.getScheduleId() : null);
        a.setLateMinutes(0);
        a.setEarlyMinutes(0);
        a.setWorkHours(BigDecimal.ZERO);
        if (userSchedule == null) {
            a.setStatus("休息");
            a.setRemark("当日无排班");
        } else {
            a.setStatus("缺卡");
            a.setRemark("打卡触发，待计算");
        }
        attendanceService.insert(a);
        return a;
    }

    /** 判断时间点是否落在 [开始, 截止] 闭区间内 */
    private boolean inWindow(LocalTime now, LocalTime from, LocalTime to) {
        return !now.isBefore(from) && !now.isAfter(to);
    }

    private String deduceClockType(Long userId, LocalDateTime clockTime, SysSchedule schedule, String requestedType,
                                   List<AttendanceClockLog> todayLogs) {
        LocalDate date = clockTime.toLocalDate();

        long inCount = todayLogs.stream().filter(l -> "IN".equals(l.getClockType())).count();
        long outCount = todayLogs.stream().filter(l -> "OUT".equals(l.getClockType())).count();

        if (inCount >= 2 && outCount >= 2) {
            return null;
        }

        if (schedule == null) {
            throw new RuntimeException("当日无排班，无法打卡");
        }

        LocalTime now = clockTime.toLocalTime();

        // 按当前排班动态生成四段打卡窗，落在哪一段就打哪一张卡；都不在就拒绝
        List<ScheduleSlots.Slot> slots = ScheduleSlots.resolve(schedule);
        ScheduleSlots.Slot matched = null;
        for (ScheduleSlots.Slot sl : slots) {
            if (inWindow(now, sl.start, sl.end)) { matched = sl; break; }
        }

        String windowType;
        int targetInIdx = -1;
        int targetOutIdx = -1;
        LocalTime slotStart;
        LocalTime slotEnd;
        if (matched == null) {
            ScheduleSlots.Slot in1 = slots.get(0);
            ScheduleSlots.Slot out1 = slots.get(1);
            ScheduleSlots.Slot in2 = slots.get(2);
            ScheduleSlots.Slot out2 = slots.get(3);
            if (now.isAfter(in1.end) && now.isBefore(out1.start)) {
                throw new RuntimeException("已过上班打卡时间（" + in1.start + "-" + in1.end + "），不能再打卡，请提交补卡申请");
            }
            if (now.isAfter(in2.end) && now.isBefore(out2.start)) {
                throw new RuntimeException("已过午休返岗打卡时间（" + in2.start + "-" + in2.end + "），不能再打卡，请提交补卡申请");
            }
            StringBuilder tip = new StringBuilder();
            for (ScheduleSlots.Slot sl : slots) {
                if (tip.length() > 0) tip.append(" / ");
                tip.append(sl.label).append(" ").append(sl.start).append("-").append(sl.end);
            }
            throw new RuntimeException("当前不在可打卡时段（" + tip + "），暂不可打卡");
        }
        windowType = matched.key.startsWith("IN") ? "IN" : "OUT";
        if ("IN".equals(windowType)) {
            targetInIdx = matched.key.equals("IN1") ? 0 : 1;
        } else {
            targetOutIdx = matched.key.equals("OUT1") ? 0 : 1;
        }
        slotStart = matched.start;
        slotEnd = matched.end;

        // 槽位顺序校验：后一个槽位以前一个槽位已打卡为前提，避免下午/傍晚重复补打
        if ("IN".equals(windowType)) {
            if (targetInIdx == 1 && inCount < 1) {
                throw new RuntimeException("上午上班卡尚未打卡，请先提交补卡申请补齐上午卡");
            }
        } else {
            if (targetOutIdx == 0 && inCount < 1) {
                throw new RuntimeException("请先完成上班打卡，再打午休下班卡");
            }
            if (targetOutIdx == 1 && outCount < 1) {
                throw new RuntimeException("午休下班卡尚未打卡，请先提交补卡申请补齐午休卡");
            }
        }

        String deduced;
        if ("IN".equals(requestedType) || "OUT".equals(requestedType)) {
            // 前端槽位必须与当前排班窗口一致，避免把上班/下班卡打错时段
            if (!requestedType.equals(windowType)) {
                throw new RuntimeException("当前不是" + ("IN".equals(windowType) ? "上班" : "下班") + "打卡时段，请按排班时间打卡");
            }
            deduced = requestedType;
        } else {
            deduced = windowType;
        }

        // 上班卡截止校验：超过截止时间，尚未打第一张上班卡 → 禁止自行打卡
        if ("IN".equals(deduced) && inCount == 0 && targetInIdx == 0) {
            LocalTime deadline = schedule.getClockInDeadline();
            if (deadline != null && now.isAfter(deadline)) {
                throw new RuntimeException("上班卡截止时间（" + deadline + "）已过，无法自行打卡，请提交补卡申请");
            }
        }
        // 下班卡截止校验：超过截止时间，尚未打最后一张下班卡 → 禁止自行打卡
        if ("OUT".equals(deduced) && outCount == 0 && targetOutIdx == 1) {
            LocalTime deadline = schedule.getClockOutDeadline();
            if (deadline != null && now.isAfter(deadline)) {
                throw new RuntimeException("下班卡截止时间（" + deadline + "）已过，无法自行打卡，请提交补卡申请");
            }
        }

        // 同一个时间窗只能打一次卡：库里 clock_type 只有 IN/OUT，不区分上午上班和午休返岗，
        // 只数张数会放过“上午窗口连打两张 IN”，所以按时间窗逐条比对已经打过的记录
        for (AttendanceClockLog old : todayLogs) {
            if (old.getClockTime() == null || !deduced.equals(old.getClockType())) {
                continue;
            }
            LocalTime t = old.getClockTime().toLocalTime();
            if (!t.isBefore(slotStart) && !t.isAfter(slotEnd)) {
                throw new RuntimeException("该时段已打卡，请勿重复打卡");
            }
        }

        // 同方向已打满（IN 两张 / OUT 两张）时拦截重复打卡
        if ("IN".equals(deduced) && inCount >= 2) {
            throw new RuntimeException("今日上班卡已打满，请勿重复打卡");
        }
        if ("OUT".equals(deduced) && outCount >= 2) {
            throw new RuntimeException("今日下班卡已打满，请勿重复打卡");
        }
        return deduced;
    }

    /**
     * 重算当天考勤汇总。请假、出差、排班、班次、当天打卡都由调用方查好传进来，
     * 避免一次打卡里对同一批数据反复查库（数据库在另一台机器上，每次往返都要几十毫秒）。
     */
    private void recalculateAttendance(Long userId, LocalDate date, LeaveApply approvedLeave,
                                       BusinessTripApply activeTrip, SysUserSchedule userSchedule,
                                       SysSchedule schedule, Attendance exist,
                                       List<AttendanceClockLog> todayLogs) {
        if (approvedLeave != null) {
            exist.setLateMinutes(0);
            exist.setEarlyMinutes(0);
            exist.setWorkHours(BigDecimal.ZERO);
            exist.setStatus("请假");
            exist.setRemark(approvedLeave.getLeaveType());
            attendanceService.update(exist);
            return;
        }

        if (activeTrip != null && "approved".equalsIgnoreCase(activeTrip.getAuditStatus())) {
            exist.setLateMinutes(0);
            exist.setEarlyMinutes(0);
            exist.setWorkHours(BigDecimal.ZERO);
            exist.setStatus("出差");
            exist.setRemark(activeTrip.getDestination());
            attendanceService.update(exist);
            return;
        }

        if (userSchedule == null) {
            if (!"休息".equals(exist.getStatus())) {
                exist.setLateMinutes(0);
                exist.setEarlyMinutes(0);
                exist.setWorkHours(BigDecimal.ZERO);
                exist.setStatus("休息");
                exist.setRemark("当日无排班");
                attendanceService.update(exist);
            }
            return;
        }

        if (schedule == null) {
            return;
        }

        LocalTime morningIn = null;
        LocalTime lunchOut = null;
        LocalTime lunchIn = null;
        LocalTime eveningOut = null;

        List<AttendanceClockLog> sortedLogs = todayLogs.stream()
                .sorted((a, b) -> a.getClockTime().compareTo(b.getClockTime()))
                .toList();

        int inIdx = 0, outIdx = 0;
        for (AttendanceClockLog l : sortedLogs) {
            LocalTime t = l.getClockTime().toLocalTime();
            if ("IN".equals(l.getClockType())) {
                if (inIdx == 0) morningIn = t;
                else if (inIdx == 1) lunchIn = t;
                inIdx++;
            } else {
                if (outIdx == 0) lunchOut = t;
                else if (outIdx == 1) eveningOut = t;
                outIdx++;
            }
        }

        LocalTime actualIn = morningIn;
        LocalTime actualOut = eveningOut;

        LocalTime lunchStart = schedule.getLunchStart() != null ? schedule.getLunchStart() : LocalTime.of(12, 0);
        LocalTime lunchEnd = schedule.getLunchEnd() != null ? schedule.getLunchEnd() : LocalTime.of(13, 30);
        LocalTime startTime = schedule.getStartTime();
        LocalTime endTime = schedule.getEndTime();

        int lateMinutes = 0;
        int earlyMinutes = 0;
        String status = "正常";
        StringBuilder remark = new StringBuilder();

        boolean hasValidMorningIn = morningIn != null && !morningIn.isAfter(lunchStart);
        boolean hasValidEveningOut = eveningOut != null && !eveningOut.isBefore(lunchEnd);
        /* 当天下班打卡窗口还没结束时，缺的第二张 OUT 只是“还没到点”，不能提前判成缺下班卡 */
        boolean eveningNotDue = ScheduleSlots.beforeEveningDeadline(date, schedule);

        if (!hasValidMorningIn && !hasValidEveningOut && !eveningNotDue) {
            status = "缺卡";
            remark.append("上下班均未打卡");
        } else {
            if (!hasValidMorningIn) {
                status = "缺卡";
                remark.append("上班未打卡");
            } else {
                if (actualIn.isAfter(startTime)) {
                    int diff = (int) Duration.between(startTime, actualIn).toMinutes();
                    lateMinutes = Math.max(0, diff - (schedule.getLateTolerance() == null ? 0 : schedule.getLateTolerance()));
                    if (lateMinutes > 0) {
                        status = "迟到";
                        remark.append("迟到").append(lateMinutes).append("分钟");
                    }
                }
            }

            if (hasValidEveningOut) {
                if (actualOut.isBefore(endTime)) {
                    int diff = (int) Duration.between(actualOut, endTime).toMinutes();
                    earlyMinutes = Math.max(0, diff - (schedule.getEarlyTolerance() == null ? 0 : schedule.getEarlyTolerance()));
                    if (earlyMinutes > 0) {
                        if ("迟到".equals(status)) {
                            status = "迟到+早退";
                            remark.append("，早退").append(earlyMinutes).append("分钟");
                        } else if ("正常".equals(status)) {
                            status = "早退";
                            remark.append("早退").append(earlyMinutes).append("分钟");
                        }
                    }
                }
            } else if (!eveningNotDue) {
                /* 已过下班窗口仍没打下班卡，才算缺下班卡；窗口未结束则保留上午的状态（如迟到） */
                if (!"正常".equals(status)) {
                    remark.append("，");
                }
                status = "缺卡";
                remark.append("下班未打卡");
            }
        }

        BigDecimal workHours = BigDecimal.ZERO;
        long minutes = 0;
        if (hasValidMorningIn) {
            LocalTime morningEnd = lunchOut != null ? lunchOut : lunchStart;
            if (morningEnd.isAfter(morningIn)) {
                minutes += Duration.between(morningIn, morningEnd).toMinutes();
            }
        }
        if (hasValidEveningOut) {
            LocalTime afternoonStart = lunchIn != null ? lunchIn : lunchEnd;
            if (eveningOut.isAfter(afternoonStart)) {
                minutes += Duration.between(afternoonStart, eveningOut).toMinutes();
            }
        }
        if (minutes > 0) {
            workHours = BigDecimal.valueOf(minutes).divide(BigDecimal.valueOf(60), 1, BigDecimal.ROUND_HALF_UP);
        }

        exist.setScheduleId(userSchedule.getScheduleId());
        exist.setLateMinutes(lateMinutes);
        exist.setEarlyMinutes(earlyMinutes);
        exist.setWorkHours(workHours);
        exist.setStatus(status);
        exist.setRemark(remark.length() > 0 ? remark.toString() : "");
        attendanceService.update(exist);
    }
}