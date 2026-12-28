package com.hrm.client.service.impl;

import com.hrm.client.service.AttendanceService;
import com.hrm.common.entity.*;
import com.hrm.common.mapper.*;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

@Service
public class AttendanceServiceImpl implements AttendanceService {

    private final AttendanceMapper attendanceMapper;
    private final SysUserScheduleMapper sysUserScheduleMapper;
    private final SysScheduleMapper sysScheduleMapper;
    private final SysWorkCalendarMapper sysWorkCalendarMapper;
    private final SysUserMapper sysUserMapper;
    private final LeaveApplyMapper leaveApplyMapper;
    private final BusinessTripApplyMapper businessTripApplyMapper;
    private final AttendanceClockLogMapper attendanceClockLogMapper;
    private final OvertimeApplyMapper overtimeApplyMapper;
    private final ClockRepairApplyMapper clockRepairApplyMapper;

    public AttendanceServiceImpl(AttendanceMapper attendanceMapper,
                                 SysUserScheduleMapper sysUserScheduleMapper,
                                 SysScheduleMapper sysScheduleMapper,
                                 SysWorkCalendarMapper sysWorkCalendarMapper,
                                 SysUserMapper sysUserMapper,
                                 LeaveApplyMapper leaveApplyMapper,
                                 BusinessTripApplyMapper businessTripApplyMapper,
                                 AttendanceClockLogMapper attendanceClockLogMapper,
                                 OvertimeApplyMapper overtimeApplyMapper,
                                 ClockRepairApplyMapper clockRepairApplyMapper) {
        this.attendanceMapper = attendanceMapper;
        this.sysUserScheduleMapper = sysUserScheduleMapper;
        this.sysScheduleMapper = sysScheduleMapper;
        this.sysWorkCalendarMapper = sysWorkCalendarMapper;
        this.sysUserMapper = sysUserMapper;
        this.leaveApplyMapper = leaveApplyMapper;
        this.businessTripApplyMapper = businessTripApplyMapper;
        this.attendanceClockLogMapper = attendanceClockLogMapper;
        this.overtimeApplyMapper = overtimeApplyMapper;
        this.clockRepairApplyMapper = clockRepairApplyMapper;
    }

    @Override
    public void recalcForUserAndDate(Long userId, LocalDate date) {
        Long deptId = resolveDeptId(userId);
        SysWorkCalendar cal = sysWorkCalendarMapper.selectEffectiveByDate(date, deptId);
        if (cal != null) {
            if (cal.getType() == 0 || cal.getType() == 2) {
                attendanceMapper.deleteByUserAndDate(userId, date);
                return;
            }
        } else {
            DayOfWeek dow = date.getDayOfWeek();
            if (dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY) {
                attendanceMapper.deleteByUserAndDate(userId, date);
                return;
            }
        }

        SysUserSchedule userSched = sysUserScheduleMapper.selectByUserAndDate(userId.intValue(), date);
        if (userSched == null) {
            attendanceMapper.deleteByUserAndDate(userId, date);
            return;
        }
        SysSchedule sched = sysScheduleMapper.selectById(userSched.getScheduleId());
        if (sched == null) {
            attendanceMapper.deleteByUserAndDate(userId, date);
            return;
        }

        Attendance existing = attendanceMapper.selectByUserAndDate(userId, date);
        Attendance att = existing != null ? existing : new Attendance();
        att.setUserId(userId);
        att.setClockDate(date);
        att.setScheduleId(sched.getId());

        LeaveApply leave = leaveApplyMapper.selectApprovedByUserAndDate(userId, date);
        if (leave != null) {
            att.setLeaveApplyId(Long.valueOf(leave.getId()));
            att.setStatus("请假");
            att.setRemark("请假：" + leave.getLeaveType()
                    + (leave.getTotalDay() != null ? leave.getTotalDay() + "天" : ""));
            att.setLateMinutes(0);
            att.setEarlyMinutes(0);
            att.setWorkHours(BigDecimal.ZERO);
            att.setOvertimeApplyId(null);
            save(att, existing != null);
            return;
        }

        BusinessTripApply trip = businessTripApplyMapper.selectApprovedByUserAndDate(userId, date);
        if (trip != null) {
            att.setTripApplyId(trip.getId());
            att.setStatus("出差");
            att.setRemark("出差：" + trip.getDestination());
            att.setLateMinutes(0);
            att.setEarlyMinutes(0);
            /* 出差算正常出勤：按排班表当天的标准工时记一天，不再乘出差总天数 */
            att.setWorkHours(scheduledHours(sched));
            att.setOvertimeApplyId(null);
            save(att, existing != null);
            return;
        }

        LocalDateTime dayStart = date.atStartOfDay();
        LocalDateTime dayEnd = date.atTime(LocalTime.MAX);
        List<AttendanceClockLog> logs = attendanceClockLogMapper.selectByUserAndDate(userId, dayStart, dayEnd);

        LocalTime clockIn = null;
        LocalTime clockOut = null;
        for (AttendanceClockLog log : logs) {
            LocalTime t = log.getClockTime().toLocalTime();
            if ("IN".equalsIgnoreCase(log.getClockType())) {
                if (clockIn == null || t.isBefore(clockIn)) clockIn = t;
            } else if ("OUT".equalsIgnoreCase(log.getClockType())) {
                if (clockOut == null || t.isAfter(clockOut)) clockOut = t;
            }
        }

        List<ClockRepairApply> repairs = clockRepairApplyMapper.selectApprovedByUserAndDate(userId, date);
        for (ClockRepairApply r : repairs) {
            LocalTime repairTime = r.getTargetClockTime() != null ? r.getTargetClockTime().toLocalTime() : null;
            if (repairTime == null) continue;
            if ("IN".equalsIgnoreCase(r.getClockType()) && clockIn == null) {
                clockIn = repairTime;
            } else if ("OUT".equalsIgnoreCase(r.getClockType()) && clockOut == null) {
                clockOut = repairTime;
            }
        }

        LocalTime expectedIn = sched.getStartTime();
        LocalTime expectedOut = sched.getEndTime();

        int lateMin = 0;
        int earlyMin = 0;
        BigDecimal workH = BigDecimal.ZERO;
        String status = "正常";

        if (clockIn == null && clockOut == null) {
            status = "缺卡";
        } else {
            if (clockIn != null && clockIn.isAfter(expectedIn)) {
                lateMin = (int) java.time.Duration.between(expectedIn, clockIn).toMinutes();
                if (sched.getLateTolerance() != null && lateMin <= sched.getLateTolerance()) {
                    lateMin = 0;
                } else if (lateMin > 0) {
                    status = "迟到";
                }
            }
            boolean eveningNotDue = com.hrm.client.service.ScheduleSlots.beforeEveningDeadline(date, sched);
            if (clockOut != null && clockOut.isBefore(expectedOut) && !eveningNotDue) {
                earlyMin = (int) java.time.Duration.between(clockOut, expectedOut).toMinutes();
                if (sched.getEarlyTolerance() != null && earlyMin <= sched.getEarlyTolerance()) {
                    earlyMin = 0;
                } else if (earlyMin > 0) {
                    status = "早退";
                }
            }
            if (clockIn != null && clockOut != null) {
                long totalMin = java.time.Duration.between(clockIn, clockOut).toMinutes();
                long lunchMin = 0;
                if (sched.getLunchStart() != null && sched.getLunchEnd() != null) {
                    LocalDateTime ls = LocalDateTime.of(date, sched.getLunchStart());
                    LocalDateTime le = LocalDateTime.of(date, sched.getLunchEnd());
                    LocalDateTime cin = LocalDateTime.of(date, clockIn);
                    LocalDateTime cout = LocalDateTime.of(date, clockOut);
                    long overlapStart = Math.max(cin.toEpochSecond(java.time.ZoneOffset.UTC),
                                                 ls.toEpochSecond(java.time.ZoneOffset.UTC));
                    long overlapEnd = Math.min(cout.toEpochSecond(java.time.ZoneOffset.UTC),
                                               le.toEpochSecond(java.time.ZoneOffset.UTC));
                    lunchMin = Math.max(0, overlapEnd - overlapStart) / 60;
                }
                workH = BigDecimal.valueOf(Math.max(0, totalMin - lunchMin))
                        .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
            }
        }

        if (repairs != null && !repairs.isEmpty() && "缺卡".equals(status)) {
            status = "补卡";
        }

        List<OvertimeApply> overtimes = overtimeApplyMapper.selectApprovedByUserAndDate(userId, date);
        BigDecimal overtimeH = BigDecimal.ZERO;
        Integer overtimeApplyId = null;
        for (OvertimeApply ot : overtimes) {
            if (ot.getOvertimeHours() != null) {
                overtimeH = overtimeH.add(ot.getOvertimeHours());
                overtimeApplyId = ot.getId();
            }
        }
        if (overtimeApplyId != null) {
            att.setOvertimeApplyId(Long.valueOf(overtimeApplyId));
            workH = workH.add(overtimeH);
        }

        att.setLateMinutes(lateMin);
        att.setEarlyMinutes(earlyMin);
        att.setWorkHours(workH.setScale(2, RoundingMode.HALF_UP));
        att.setStatus(status);
        att.setRemark(null);
        save(att, existing != null);
    }

    /* 排班表当天的标准工时：上下班时长减去午休，出差等非打卡日按这个记 */
    private BigDecimal scheduledHours(SysSchedule sched) {
        if (sched == null || sched.getStartTime() == null || sched.getEndTime() == null) {
            return BigDecimal.valueOf(8);
        }
        long totalMin = Duration.between(sched.getStartTime(), sched.getEndTime()).toMinutes();
        long lunchMin = 0;
        if (sched.getLunchStart() != null && sched.getLunchEnd() != null) {
            lunchMin = Math.max(0, Duration.between(sched.getLunchStart(), sched.getLunchEnd()).toMinutes());
        }
        long workMin = Math.max(0, totalMin - lunchMin);
        return BigDecimal.valueOf(workMin).divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
    }

    private void save(Attendance att, boolean update) {
        if (update) {
            attendanceMapper.update(att);
        } else {
            attendanceMapper.insert(att);
        }
    }

    @Override
    public void recalcRange(Long userId, LocalDate start, LocalDate end) {
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            recalcForUserAndDate(userId, d);
        }
    }

    @Override
    public Attendance getByUserAndDate(Long userId, LocalDate date) {
        return attendanceMapper.selectByUserAndDate(userId, date);
    }

    @Override
    public List<Attendance> getByUserAndDateRange(Long userId, LocalDate start, LocalDate end) {
        return attendanceMapper.selectByUserAndDateRange(userId, start, end);
    }

    @Override
    public Map<String, Object> getMonthlySummary(Long userId, LocalDate start, LocalDate end) {
        return attendanceMapper.selectMonthlySummary(userId, start, end);
    }

    @Override
    public void insert(Attendance attendance) {
        attendanceMapper.insert(attendance);
    }

    @Override
    public void update(Attendance attendance) {
        attendanceMapper.update(attendance);
    }

    private Long resolveDeptId(Long userId) {
        if (userId == null) {
            return 0L;
        }
        SysUser user = sysUserMapper.selectById(userId.intValue());
        return (user != null && user.getDeptId() != null) ? user.getDeptId() : 0L;
    }
}