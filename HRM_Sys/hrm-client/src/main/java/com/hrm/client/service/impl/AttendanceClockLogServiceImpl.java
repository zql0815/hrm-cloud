package com.hrm.client.service.impl;

import com.hrm.client.service.AttendanceClockLogService;
import com.hrm.client.service.AttendanceService;
import com.hrm.client.service.SysScheduleService;
import com.hrm.client.service.SysUserScheduleService;
import com.hrm.common.entity.*;
import com.hrm.common.mapper.AttendanceClockLogMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Service
public class AttendanceClockLogServiceImpl implements AttendanceClockLogService {

    @Autowired
    private AttendanceClockLogMapper attendanceClockLogMapper;

    @Autowired
    private SysUserScheduleService sysUserScheduleService;

    @Autowired
    private SysScheduleService sysScheduleService;

    @Autowired
    private AttendanceService attendanceService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void clockIn(AttendanceClockLog log) {
        if (log.getClockTime() == null) {
            log.setClockTime(LocalDateTime.now());
        }

        LocalDate date = log.getClockTime().toLocalDate();
        SysUserSchedule userSchedule = sysUserScheduleService.selectByUserAndDate(log.getUserId(), date);
        SysSchedule schedule = null;
        if (userSchedule != null) {
            schedule = sysScheduleService.selectById(userSchedule.getScheduleId());
        }

        String deduced = deduceClockType(log.getUserId(), log.getClockTime(), schedule);
        if (deduced == null) {
            throw new RuntimeException("今日已完成全部4次打卡，无需再次打卡");
        }
        log.setClockType(deduced);

        Long attendanceId = ensureAttendance(log.getUserId(), date, userSchedule);
        log.setAttendanceId(attendanceId);

        attendanceClockLogMapper.insert(log);

        recalculateAttendance(log.getUserId(), date);
    }

    @Override
    public List<AttendanceClockLog> selectByUserAndDate(Long userId, LocalDateTime startTime, LocalDateTime endTime) {
        return attendanceClockLogMapper.selectByUserAndDate(userId, startTime, endTime);
    }

    private Long ensureAttendance(Long userId, LocalDate date, SysUserSchedule userSchedule) {
        Attendance exist = attendanceService.getByUserAndDate(userId, date);
        if (exist != null) {
            return exist.getId();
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
        return a.getId();
    }

    private String deduceClockType(Long userId, LocalDateTime clockTime, SysSchedule schedule) {
        LocalDate date = clockTime.toLocalDate();
        LocalDateTime startOfDay = date.atStartOfDay();
        LocalDateTime endOfDay = date.plusDays(1).atStartOfDay();
        List<AttendanceClockLog> todayLogs = attendanceClockLogMapper.selectByUserAndDate(
                userId, startOfDay, endOfDay);

        long inCount = todayLogs.stream().filter(l -> "IN".equals(l.getClockType())).count();
        long outCount = todayLogs.stream().filter(l -> "OUT".equals(l.getClockType())).count();

        if (inCount >= 2 && outCount >= 2) {
            return null;
        }

        if (schedule == null) {
            throw new RuntimeException("当日无排班，无法打卡");
        }

        LocalTime now = clockTime.toLocalTime();
        LocalTime startTime = schedule.getStartTime() != null ? schedule.getStartTime() : LocalTime.of(9, 0);
        LocalTime endTime = schedule.getEndTime() != null ? schedule.getEndTime() : LocalTime.of(18, 0);
        LocalTime lunchStart = schedule.getLunchStart() != null ? schedule.getLunchStart() : LocalTime.of(12, 0);
        LocalTime lunchEnd = schedule.getLunchEnd() != null ? schedule.getLunchEnd() : LocalTime.of(13, 30);

        LocalTime beforeStart = startTime.minusHours(2);
        LocalTime beforeEnd = endTime.minusHours(2);
        LocalTime afterEnd = endTime.plusHours(2);

        if (!now.isBefore(beforeStart) && !now.isAfter(afterEnd)) {
            // 在合理的大时间范围内
        } else {
            throw new RuntimeException("不在打卡时间段内（" + beforeStart + " ~ " + afterEnd + "）");
        }

        if (inCount <= outCount) {
            // 推断为 IN，需要校验对应时间窗口
            // 第1次IN：上班打卡  beforeStart ~ lunchStart
            // 第2次IN：午休回来  lunchEnd ~ beforeEnd
            if (inCount == 0) {
                if (now.isAfter(lunchStart)) {
                    throw new RuntimeException("上班打卡时间已过（" + beforeStart + " ~ " + lunchStart + "）");
                }
            } else if (inCount == 1) {
                if (now.isBefore(lunchEnd)) {
                    throw new RuntimeException("午休打卡时间未到（" + lunchEnd + " ~ " + beforeEnd + "）");
                }
            }
            return "IN";
        } else {
            // 推断为 OUT，需要校验对应时间窗口
            // 第1次OUT：午休下班  lunchStart - 1h ~ lunchEnd + 30min
            // 第2次OUT：下班打卡  beforeEnd ~ afterEnd
            if (outCount == 0) {
                LocalTime windowStart = lunchStart.minusHours(1);
                LocalTime windowEnd = lunchEnd.plusMinutes(30);
                if (now.isBefore(windowStart) || now.isAfter(windowEnd)) {
                    throw new RuntimeException("午休下班打卡时间未到（" + windowStart + " ~ " + windowEnd + "）");
                }
            } else if (outCount == 1) {
                if (now.isBefore(beforeEnd)) {
                    throw new RuntimeException("下班打卡时间未到（" + beforeEnd + " ~ " + afterEnd + "）");
                }
            }
            return "OUT";
        }
    }

    private void recalculateAttendance(Long userId, LocalDate date) {
        SysUserSchedule userSchedule = sysUserScheduleService.selectByUserAndDate(userId, date);
        if (userSchedule == null) {
            Attendance exist = attendanceService.getByUserAndDate(userId, date);
            if (exist != null && !"休息".equals(exist.getStatus())) {
                exist.setLateMinutes(0);
                exist.setEarlyMinutes(0);
                exist.setWorkHours(BigDecimal.ZERO);
                exist.setStatus("休息");
                exist.setRemark("当日无排班");
                attendanceService.update(exist);
            }
            return;
        }

        SysSchedule schedule = sysScheduleService.selectById(userSchedule.getScheduleId());
        if (schedule == null) {
            return;
        }

        LocalDateTime startOfDay = date.atStartOfDay();
        LocalDateTime endOfDay = date.plusDays(1).atStartOfDay();
        List<AttendanceClockLog> todayLogs = attendanceClockLogMapper.selectByUserAndDate(
                userId, startOfDay, endOfDay);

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

        if (!hasValidMorningIn && !hasValidEveningOut) {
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

            if (!hasValidEveningOut) {
                if (!"正常".equals(status)) {
                    remark.append("，");
                }
                status = "缺卡";
                remark.append("下班未打卡");
            } else {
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

        Attendance exist = attendanceService.getByUserAndDate(userId, date);
        if (exist != null) {
            exist.setScheduleId(userSchedule.getScheduleId());
            exist.setLateMinutes(lateMinutes);
            exist.setEarlyMinutes(earlyMinutes);
            exist.setWorkHours(workHours);
            exist.setStatus(status);
            exist.setRemark(remark.length() > 0 ? remark.toString() : "");
            attendanceService.update(exist);
        }
    }
}