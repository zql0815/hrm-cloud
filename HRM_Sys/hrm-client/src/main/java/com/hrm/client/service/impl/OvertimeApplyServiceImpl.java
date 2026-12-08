package com.hrm.client.service.impl;

import com.hrm.client.service.AttendanceService;
import com.hrm.client.service.OvertimeApplyService;
import com.hrm.client.service.SysUserScheduleService;
import com.hrm.common.config.GlobalConstant;
import com.hrm.common.entity.OvertimeApply;
import com.hrm.common.entity.SysDept;
import com.hrm.common.entity.SysRole;
import com.hrm.common.entity.SysSchedule;
import com.hrm.common.entity.SysUser;
import com.hrm.common.entity.SysUserSchedule;
import com.hrm.common.entity.SysWorkCalendar;
import com.hrm.common.mapper.OvertimeApplyMapper;
import com.hrm.common.mapper.SysDeptMapper;
import com.hrm.common.mapper.SysRoleMapper;
import com.hrm.common.mapper.SysScheduleMapper;
import com.hrm.common.mapper.SysUserMapper;
import com.hrm.common.mapper.SysUserRoleMapper;
import com.hrm.common.mapper.SysWorkCalendarMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

@Service
public class OvertimeApplyServiceImpl implements OvertimeApplyService {

    private static final BigDecimal SINGLE_MAX_HOURS = new BigDecimal("3");
    private static final BigDecimal DAY_MAX_HOURS = new BigDecimal("3");
    private static final BigDecimal WEEK_MAX_HOURS = new BigDecimal("12");
    private static final BigDecimal MONTH_MAX_HOURS = new BigDecimal("36");

    private final OvertimeApplyMapper overtimeApplyMapper;
    private final AttendanceService attendanceService;
    private final SysUserMapper userMapper;
    private final SysDeptMapper deptMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysUserScheduleService userScheduleService;
    private final SysScheduleMapper scheduleMapper;
    private final SysWorkCalendarMapper workCalendarMapper;

    public OvertimeApplyServiceImpl(OvertimeApplyMapper overtimeApplyMapper,
                                    AttendanceService attendanceService,
                                    SysUserMapper userMapper,
                                    SysDeptMapper deptMapper,
                                    SysRoleMapper roleMapper,
                                    SysUserRoleMapper userRoleMapper,
                                    SysUserScheduleService userScheduleService,
                                    SysScheduleMapper scheduleMapper,
                                    SysWorkCalendarMapper workCalendarMapper) {
        this.overtimeApplyMapper = overtimeApplyMapper;
        this.attendanceService = attendanceService;
        this.userMapper = userMapper;
        this.deptMapper = deptMapper;
        this.roleMapper = roleMapper;
        this.userRoleMapper = userRoleMapper;
        this.userScheduleService = userScheduleService;
        this.scheduleMapper = scheduleMapper;
        this.workCalendarMapper = workCalendarMapper;
    }

    @Override
    public void add(OvertimeApply overtimeApply) {
        overtimeApply.setOvertimeHours(calcOvertimeHours(overtimeApply.getStartTime(), overtimeApply.getEndTime()));

        validateRequiredFields(overtimeApply);
        validateWithinOneWeek(overtimeApply);
        validateWorkDay(overtimeApply);
        validateNotPastTime(overtimeApply);
        validateHoursLimits(overtimeApply, null);
        validateOvertimeTime(overtimeApply);
        validateNoDuplicateOnSameDay(overtimeApply);

        overtimeApply.setAuditStatus("PENDING");
        overtimeApply.setAuditLevel(1);
        overtimeApply.setTemplateId(null);
        overtimeApply.setCurrentNodeId(null);
        overtimeApply.setCurrentAuditorId(findFirstAuditor(overtimeApply.getUserId()));
        overtimeApplyMapper.insert(overtimeApply);
    }

    @Override
    public void edit(OvertimeApply overtimeApply) {
        OvertimeApply before = overtimeApplyMapper.selectById(overtimeApply.getId());
        if (before == null) {
            throw new RuntimeException("加班申请不存在");
        }
        if (!"PENDING".equalsIgnoreCase(before.getAuditStatus())) {
            throw new RuntimeException("仅待审批状态可编辑");
        }

        overtimeApply.setUserId(before.getUserId());
        overtimeApply.setOvertimeHours(calcOvertimeHours(overtimeApply.getStartTime(), overtimeApply.getEndTime()));

        validateRequiredFields(overtimeApply);
        validateWithinOneWeek(overtimeApply);
        validateWorkDay(overtimeApply);
        validateNotPastTime(overtimeApply);
        validateHoursLimits(overtimeApply, before);
        validateOvertimeTime(overtimeApply);

        overtimeApply.setAuditStatus(before.getAuditStatus());
        overtimeApply.setAuditLevel(before.getAuditLevel());
        overtimeApply.setCurrentNodeId(before.getCurrentNodeId());
        overtimeApply.setCurrentAuditorId(before.getCurrentAuditorId());
        overtimeApplyMapper.update(overtimeApply);
        triggerRecalcIfStatusChanged(before, overtimeApply);
    }

    private void validateRequiredFields(OvertimeApply apply) {
        if (apply.getReason() == null || apply.getReason().trim().isEmpty()) {
            throw new RuntimeException("加班原因不能为空");
        }
        if (apply.getOvertimeLocation() == null || apply.getOvertimeLocation().trim().isEmpty()) {
            throw new RuntimeException("加班地点不能为空");
        }
        if (apply.getStartTime() == null) {
            throw new RuntimeException("加班开始时间不能为空");
        }
        if (apply.getEndTime() == null) {
            throw new RuntimeException("加班结束时间不能为空");
        }
    }

    private void validateNotPastTime(OvertimeApply apply) {
        if (apply.getStartTime() != null && apply.getStartTime().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("不能申请过去的加班时间");
        }
    }

    private void validateWithinOneWeek(OvertimeApply apply) {
        if (apply.getStartTime() == null) return;
        LocalDate day = apply.getStartTime().toLocalDate();
        LocalDate today = LocalDate.now();
        LocalDate weekStart = today.with(TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY));
        LocalDate weekEnd = weekStart.plusDays(6);
        if (day.isBefore(weekStart)) {
            throw new RuntimeException("加班仅限本周内申请");
        }
        if (day.isAfter(weekEnd)) {
            throw new RuntimeException("加班仅限本周内申请");
        }
    }

    private void validateWorkDay(OvertimeApply apply) {
        if (apply.getStartTime() == null || apply.getUserId() == null) return;
        LocalDate day = apply.getStartTime().toLocalDate();
        Integer userId = apply.getUserId();

        int dow = day.getDayOfWeek().getValue();
        if (dow == 1) {
            throw new RuntimeException("周一不可加班，仅允许周二至周五加班");
        }
        if (dow == 6 || dow == 7) {
            throw new RuntimeException("双休日不可加班");
        }

        Long deptId = null;
        SysUser user = userMapper.selectById(userId);
        if (user != null && user.getDeptId() != null) {
            deptId = user.getDeptId();
        }

        SysWorkCalendar cal = workCalendarMapper.selectEffectiveByDate(day, deptId);
        if (cal == null) return;

        int type = cal.getType() != null ? cal.getType() : 1;
        String remark = cal.getRemark() != null ? cal.getRemark() : "";
        switch (type) {
            case 0:
                throw new RuntimeException("休息日(" + remark + ")不可加班");
            case 2:
                throw new RuntimeException("法定节假日(" + remark + ")不可加班");
            case 1:
            case 3:
                return;
            default:
                return;
        }
    }

    private void validateNoDuplicateOnSameDay(OvertimeApply apply) {
        if (apply.getStartTime() == null || apply.getUserId() == null) return;
        LocalDate day = apply.getStartTime().toLocalDate();
        int count = overtimeApplyMapper.countActiveByUserAndDate(apply.getUserId(), day);
        if (count > 0) {
            throw new IllegalStateException("当天已存在加班申请，不可重复提交");
        }
    }

    private void validateHoursLimits(OvertimeApply apply, OvertimeApply before) {
        BigDecimal thisHours = apply.getOvertimeHours();
        if (thisHours == null || thisHours.compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("加班时长必须大于0");
        }

        if (thisHours.compareTo(SINGLE_MAX_HOURS) > 0) {
            throw new RuntimeException("单次加班时长不能超过 " + SINGLE_MAX_HOURS + " 小时");
        }

        Integer userId = apply.getUserId();
        LocalDateTime start = apply.getStartTime();
        LocalDateTime end = apply.getEndTime();
        if (userId == null || start == null || end == null) return;

        LocalDate day = start.toLocalDate();
        LocalDateTime dayStart = day.atStartOfDay();
        LocalDateTime dayEnd = day.plusDays(1).atStartOfDay();
        BigDecimal dayTotal = sumApprovedHours(userId, dayStart, dayEnd, before);
        if (dayTotal.add(thisHours).compareTo(DAY_MAX_HOURS) > 0) {
            throw new RuntimeException("当日加班总时长将达到 " + dayTotal.add(thisHours)
                    + " 小时，超过上限 " + DAY_MAX_HOURS + " 小时");
        }

        LocalDate weekStart = day.with(TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY));
        LocalDate weekEnd = weekStart.plusDays(6);
        BigDecimal weekTotal = BigDecimal.ZERO;
        for (LocalDate d = weekStart; !d.isAfter(weekEnd); d = d.plusDays(1)) {
            BigDecimal dayTotalLoop = sumApprovedHours(userId, d.atStartOfDay(), d.plusDays(1).atStartOfDay(), before);
            weekTotal = weekTotal.add(dayTotalLoop);
        }
        if (weekTotal.add(thisHours).compareTo(WEEK_MAX_HOURS) > 0) {
            throw new RuntimeException("本周加班总时长将达到 " + weekTotal.add(thisHours)
                    + " 小时，超过上限 " + WEEK_MAX_HOURS + " 小时");
        }

        LocalDate monthStart = day.with(TemporalAdjusters.firstDayOfMonth());
        LocalDate monthEnd = day.with(TemporalAdjusters.lastDayOfMonth());
        BigDecimal monthTotal = BigDecimal.ZERO;
        for (LocalDate d = monthStart; !d.isAfter(monthEnd); d = d.plusDays(1)) {
            BigDecimal dayTotalLoop = sumApprovedHours(userId, d.atStartOfDay(), d.plusDays(1).atStartOfDay(), before);
            monthTotal = monthTotal.add(dayTotalLoop);
        }
        if (monthTotal.add(thisHours).compareTo(MONTH_MAX_HOURS) > 0) {
            throw new RuntimeException("本月加班总时长将达到 " + monthTotal.add(thisHours)
                    + " 小时，超过上限 " + MONTH_MAX_HOURS + " 小时");
        }
    }

    private BigDecimal sumApprovedHours(Integer userId, LocalDateTime startTime, LocalDateTime endTime, OvertimeApply before) {
        List<OvertimeApply> list = overtimeApplyMapper.selectApprovedByUserAndTimeRange(userId, startTime, endTime);
        BigDecimal sum = BigDecimal.ZERO;
        for (OvertimeApply o : list) {
            if (before != null && before.getId().equals(o.getId())) continue;
            if (o.getOvertimeHours() != null) {
                sum = sum.add(o.getOvertimeHours());
            }
        }
        return sum;
    }

    private Integer findFirstAuditor(Integer applicantUserId) {
        if (applicantUserId == null) return findRoleFallback(GlobalConstant.ROLE_KEY_LEADER);
        SysUser applicant = userMapper.selectById(applicantUserId);
        if (applicant != null && applicant.getDeptId() != null) {
            SysDept dept = deptMapper.selectById(applicant.getDeptId());
            if (dept != null && dept.getLeaderId() != null) {
                return dept.getLeaderId().intValue();
            }
        }
        Integer leader = findRoleFallback(GlobalConstant.ROLE_KEY_LEADER);
        if (leader != null) return leader;
        Integer admin = findRoleFallback(GlobalConstant.ROLE_KEY_ADMIN);
        return admin;
    }

    private Integer findRoleFallback(String roleKey) {
        SysRole role = roleMapper.selectByRoleKey(roleKey);
        if (role != null && role.getId() != null) {
            List<Long> userIds = userRoleMapper.selectUserIdsByRoleId(role.getId());
            if (userIds != null && !userIds.isEmpty()) {
                return userIds.get(0).intValue();
            }
        }
        return null;
    }

    @Override
    public OvertimeApply getById(Integer id) {
        return overtimeApplyMapper.selectById(id);
    }

    @Override
    public List<OvertimeApply> getAll() {
        return overtimeApplyMapper.selectAll();
    }

    @Override
    public void deleteById(Integer id) {
        OvertimeApply before = overtimeApplyMapper.selectById(id);
        if (before == null) {
            throw new RuntimeException("加班申请不存在");
        }
        if (!"PENDING".equalsIgnoreCase(before.getAuditStatus())) {
            throw new RuntimeException("仅待审批状态可撤销");
        }
        overtimeApplyMapper.deleteById(id);
    }

    @Override
    public List<OvertimeApply> getMine(Integer userId) {
        return overtimeApplyMapper.selectByUserId(userId);
    }

    private void triggerRecalcIfStatusChanged(OvertimeApply before, OvertimeApply after) {
        if (before == null || after == null) return;
        String oldStatus = before.getAuditStatus();
        String newStatus = after.getAuditStatus();
        if ("approved".equalsIgnoreCase(newStatus) && !"approved".equalsIgnoreCase(oldStatus)) {
            recalcRange(after.getUserId(), after.getStartTime(), after.getEndTime());
        } else if (!"approved".equalsIgnoreCase(newStatus) && "approved".equalsIgnoreCase(oldStatus)) {
            recalcRange(after.getUserId(), before.getStartTime(), before.getEndTime());
        }
    }

    private void recalcRange(Integer userId, LocalDateTime start, LocalDateTime end) {
        if (userId == null || start == null || end == null) return;
        LocalDate d1 = start.toLocalDate();
        LocalDate d2 = end.toLocalDate();
        for (LocalDate d = d1; !d.isAfter(d2); d = d.plusDays(1)) {
            try {
                attendanceService.recalcForUserAndDate(userId.longValue(), d);
            } catch (Exception ignored) {
            }
        }
    }

    private void validateOvertimeTime(OvertimeApply apply) {
        if (apply.getUserId() == null || apply.getStartTime() == null) return;

        LocalDate startDate = apply.getStartTime().toLocalDate();
        LocalTime startTime = apply.getStartTime().toLocalTime();

        SysUserSchedule us = userScheduleService.selectByUserAndDate(apply.getUserId(), startDate);
        if (us == null || us.getScheduleId() == null) return;

        SysSchedule schedule = scheduleMapper.selectById(us.getScheduleId());
        if (schedule == null) return;

        LocalTime endTime = schedule.getEndTime() != null ? schedule.getEndTime() : LocalTime.of(18, 0);

        if (startTime.isBefore(endTime)) {
            throw new RuntimeException("加班开始时间应晚于下班时间（" + endTime + "）");
        }

        if (apply.getEndTime() != null && apply.getEndTime().toLocalTime().isBefore(startTime)) {
            throw new RuntimeException("加班结束时间不能早于开始时间");
        }
    }

    private BigDecimal calcOvertimeHours(LocalDateTime start, LocalDateTime end) {
        if (start == null || end == null || !end.isAfter(start)) {
            return BigDecimal.ZERO;
        }
        long minutes = Duration.between(start, end).toMinutes();
        return BigDecimal.valueOf(minutes).divide(BigDecimal.valueOf(60), 2, RoundingMode.CEILING);
    }
}