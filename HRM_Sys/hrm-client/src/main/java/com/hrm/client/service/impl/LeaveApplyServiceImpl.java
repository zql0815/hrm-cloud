package com.hrm.client.service.impl;

import com.hrm.client.service.AttendanceService;
import com.hrm.client.service.LeaveApplyService;
import com.hrm.common.config.GlobalConstant;
import com.hrm.common.entity.BusinessTripApply;
import com.hrm.common.entity.LeaveApply;
import com.hrm.common.entity.SysDept;
import com.hrm.common.entity.SysRole;
import com.hrm.common.entity.SysUser;
import com.hrm.common.mapper.BusinessTripApplyMapper;
import com.hrm.common.mapper.LeaveApplyMapper;
import com.hrm.common.mapper.SysDeptMapper;
import com.hrm.common.mapper.SysRoleMapper;
import com.hrm.common.mapper.SysUserMapper;
import com.hrm.common.mapper.SysUserRoleMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

@Service
public class LeaveApplyServiceImpl implements LeaveApplyService {

    private static final int MAX_LEAVE_PER_MONTH = 3;
    private static final int MAX_ADVANCE_DAYS = 3;
    /** 单次请假天数上限：数据库 total_day 是 decimal(3,1)，最多只能存 99.9 */
    private static final int MAX_LEAVE_DAYS = 30;

    private final ConcurrentHashMap<Integer, ReentrantLock> userLocks = new ConcurrentHashMap<>();

    private final LeaveApplyMapper leaveApplyMapper;
    private final BusinessTripApplyMapper businessTripApplyMapper;
    private final AttendanceService attendanceService;
    private final SysUserMapper userMapper;
    private final SysDeptMapper deptMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;

    public LeaveApplyServiceImpl(LeaveApplyMapper leaveApplyMapper,
                                 BusinessTripApplyMapper businessTripApplyMapper,
                                 AttendanceService attendanceService,
                                 SysUserMapper userMapper,
                                 SysDeptMapper deptMapper,
                                 SysRoleMapper roleMapper,
                                 SysUserRoleMapper userRoleMapper) {
        this.leaveApplyMapper = leaveApplyMapper;
        this.businessTripApplyMapper = businessTripApplyMapper;
        this.attendanceService = attendanceService;
        this.userMapper = userMapper;
        this.deptMapper = deptMapper;
        this.roleMapper = roleMapper;
        this.userRoleMapper = userRoleMapper;
    }

    private ReentrantLock getUserLock(Integer userId) {
        return userLocks.computeIfAbsent(userId, k -> new ReentrantLock());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void add(LeaveApply leaveApply) {
        if (leaveApply.getUserId() == null) {
            throw new RuntimeException("申请人不能为空");
        }
        ReentrantLock lock = getUserLock(leaveApply.getUserId());
        lock.lock();
        try {
            validateUserActive(leaveApply.getUserId());
            validateRequiredFields(leaveApply);
            validateMonthlyLimit(leaveApply.getUserId());
            validateDates(leaveApply, null);
            validateLeaveTypeRules(leaveApply);
            validateNoOverlap(leaveApply, null);
            leaveApply.setTotalDay(calcTotalDays(leaveApply.getStartTime(), leaveApply.getEndTime()));

            leaveApply.setAuditStatus("PENDING");
            leaveApply.setAuditLevel(1);
            leaveApply.setCreateTime(LocalDateTime.now());
            leaveApply.setUpdateTime(LocalDateTime.now());
            leaveApply.setTemplateId(null);
            leaveApply.setCurrentNodeId(null);
            leaveApply.setCurrentAuditorId(findFirstAuditor(leaveApply.getUserId()));

            leaveApplyMapper.insert(leaveApply);
        } finally {
            lock.unlock();
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void edit(LeaveApply leaveApply) {
        if (leaveApply.getId() == null) {
            throw new RuntimeException("请假申请ID不能为空");
        }
        LeaveApply before = leaveApplyMapper.selectById(leaveApply.getId());
        if (before == null) {
            throw new RuntimeException("请假申请不存在");
        }
        if (!"PENDING".equalsIgnoreCase(before.getAuditStatus())) {
            throw new RuntimeException("仅待审批状态可编辑");
        }

        ReentrantLock lock = getUserLock(before.getUserId());
        lock.lock();
        try {
            validateRequiredFields(leaveApply);
            validateDates(leaveApply, leaveApply.getId());
            validateLeaveTypeRules(leaveApply);
            validateNoOverlap(leaveApply, leaveApply.getId());
            leaveApply.setTotalDay(calcTotalDays(leaveApply.getStartTime(), leaveApply.getEndTime()));

            leaveApply.setUserId(before.getUserId());
            leaveApply.setAuditStatus(before.getAuditStatus());
            leaveApply.setAuditLevel(before.getAuditLevel());
            leaveApply.setCurrentNodeId(before.getCurrentNodeId());
            leaveApply.setCurrentAuditorId(before.getCurrentAuditorId());
            leaveApply.setUpdateTime(LocalDateTime.now());
            leaveApplyMapper.update(leaveApply);
        } finally {
            lock.unlock();
        }
    }

    @Override
    public LeaveApply getById(Integer id) {
        return leaveApplyMapper.selectById(id);
    }

    @Override
    public List<LeaveApply> getMine(Integer userId) {
        return leaveApplyMapper.selectAll().stream()
                .filter(l -> userId != null && userId.equals(l.getUserId()))
                .toList();
    }

    @Override
    public List<LeaveApply> getAll() {
        return leaveApplyMapper.selectAll();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateAuditStatus(Integer id, String status, String rejectReason, Integer auditorId) {
        LeaveApply before = leaveApplyMapper.selectById(id);
        if (before == null) {
            throw new RuntimeException("请假申请不存在");
        }
        if (before.getAuditStatus() != null
                && !"PENDING".equalsIgnoreCase(before.getAuditStatus())) {
            throw new RuntimeException("非待审批状态不可操作");
        }
        if ("rejected".equalsIgnoreCase(status)
                && (rejectReason == null || rejectReason.trim().isEmpty())) {
            throw new RuntimeException("驳回必须填写驳回理由");
        }

        LeaveApply update = new LeaveApply();
        update.setId(id);
        update.setAuditStatus(status);
        update.setCurrentAuditorId(auditorId);
        update.setUpdateTime(LocalDateTime.now());
        leaveApplyMapper.update(update);

        LeaveApply after = new LeaveApply();
        after.setAuditStatus(status);
        triggerRecalcIfStatusChanged(before, after);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancel(Integer id) {
        LeaveApply before = leaveApplyMapper.selectById(id);
        if (before == null) {
            throw new RuntimeException("请假申请不存在");
        }
        if (!"PENDING".equalsIgnoreCase(before.getAuditStatus())) {
            throw new RuntimeException("仅待审批状态可撤回");
        }
        leaveApplyMapper.deleteById(id);
    }

    private void validateUserActive(Integer userId) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        if (user.getIsDeleted() != null && user.getIsDeleted() == 1) {
            throw new RuntimeException("用户已被删除");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new RuntimeException("账号已停用，无法提交申请");
        }
        if (user.getResignDate() != null && !user.getResignDate().isAfter(LocalDate.now())) {
            throw new RuntimeException("员工已离职，无法提交申请");
        }
    }

    private void validateRequiredFields(LeaveApply apply) {
        if (apply.getTitle() == null || apply.getTitle().trim().isEmpty()) {
            throw new RuntimeException("请填写请假标题");
        }
        if (apply.getLeaveType() == null || apply.getLeaveType().trim().isEmpty()) {
            throw new RuntimeException("请选择请假类型");
        }
        if (apply.getReason() == null || apply.getReason().trim().isEmpty()) {
            throw new RuntimeException("请填写请假原因");
        }
    }

    private void validateDates(LeaveApply apply, Integer excludeId) {
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = now.toLocalDate();

        if (apply.getStartTime() == null) {
            throw new RuntimeException("请选择开始时间");
        }
        if (apply.getEndTime() == null) {
            throw new RuntimeException("请选择结束时间");
        }

        LocalDate startDate = apply.getStartTime().toLocalDate();
        LocalDate endDate = apply.getEndTime().toLocalDate();

        LocalDate earliestAllowed = today.minusDays(0);
        LocalDate latestAllowed = today.plusDays(MAX_ADVANCE_DAYS);

        if (startDate.isBefore(earliestAllowed)) {
            throw new RuntimeException("开始时间不能早于今天");
        }
        if (startDate.isAfter(latestAllowed)) {
            throw new RuntimeException("请假最多可提前 " + MAX_ADVANCE_DAYS + " 天申请");
        }
        if (endDate.isBefore(startDate)) {
            throw new RuntimeException("结束时间不能早于开始时间");
        }
        // 防止把结束时间选到很远的年份，算出来的天数超出数据库字段范围
        if (endDate.isAfter(startDate.plusDays(MAX_LEAVE_DAYS))) {
            throw new RuntimeException("单次请假最多 " + MAX_LEAVE_DAYS + " 天，请拆分成多条申请");
        }

        int startHour = apply.getStartTime().getHour();
        int endHour = apply.getEndTime().getHour();
        if (startHour < 9 || startHour >= 18) {
            throw new RuntimeException("开始时间必须在 09:00 ~ 18:00 之间");
        }
        if (endHour < 9 || endHour > 18) {
            throw new RuntimeException("结束时间必须在 09:00 ~ 18:00 之间");
        }
    }

    private void validateLeaveTypeRules(LeaveApply apply) {
    }

    private void validateNoOverlap(LeaveApply apply, Integer excludeId) {
        Integer userId = apply.getUserId();
        LocalDateTime startTime = apply.getStartTime();
        LocalDateTime endTime = apply.getEndTime();
        if (userId == null || startTime == null || endTime == null) return;

        List<LeaveApply> leaveConflicts = leaveApplyMapper.selectOverlapByUserAndRange(
                userId, startTime, endTime, excludeId);
        if (leaveConflicts != null && !leaveConflicts.isEmpty()) {
            LeaveApply conflict = leaveConflicts.get(0);
            String statusText = "PENDING".equalsIgnoreCase(conflict.getAuditStatus()) ? "待审批" : "已通过";
            throw new RuntimeException("请假时间与您已存在的" + statusText + "请假申请冲突（"
                    + conflict.getStartTime().toLocalDate() + " ~ " + conflict.getEndTime().toLocalDate() + "）");
        }

        List<BusinessTripApply> tripConflicts = businessTripApplyMapper.selectOverlapByUserAndRange(
                userId.longValue(), startTime, endTime, null);
        if (tripConflicts != null && !tripConflicts.isEmpty()) {
            BusinessTripApply conflict = tripConflicts.get(0);
            String statusText = "PENDING".equalsIgnoreCase(conflict.getAuditStatus()) ? "待审批" : "已通过";
            throw new RuntimeException("请假时间与您已存在的" + statusText + "出差申请冲突（"
                    + conflict.getStartTime().toLocalDate() + " ~ " + conflict.getEndTime().toLocalDate() + "）");
        }
    }

    private void validateMonthlyLimit(Integer userId) {
        if (userId == null) return;
        YearMonth now = YearMonth.now();
        LocalDate start = now.atDay(1);
        LocalDate end = now.atEndOfMonth();
        long count = leaveApplyMapper.selectAll().stream()
                .filter(l -> userId.equals(l.getUserId()))
                .filter(l -> l.getCreateTime() != null)
                .filter(l -> !l.getCreateTime().toLocalDate().isBefore(start)
                        && !l.getCreateTime().toLocalDate().isAfter(end))
                .count();
        if (count >= MAX_LEAVE_PER_MONTH) {
            throw new RuntimeException("每月最多申请 " + MAX_LEAVE_PER_MONTH + " 次请假，本月已用完");
        }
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
        return findRoleFallback(GlobalConstant.ROLE_KEY_ADMIN);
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

    private void triggerRecalcIfStatusChanged(LeaveApply before, LeaveApply after) {
        if (before == null) return;
        String oldStatus = before.getAuditStatus();
        String newStatus = after.getAuditStatus();
        Integer uid = before.getUserId();
        if ("approved".equalsIgnoreCase(newStatus) && !"approved".equalsIgnoreCase(oldStatus)) {
            recalcRange(uid, before.getStartTime(), before.getEndTime());
        } else if (!"approved".equalsIgnoreCase(newStatus) && "approved".equalsIgnoreCase(oldStatus)) {
            recalcRange(uid, before.getStartTime(), before.getEndTime());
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

    private BigDecimal calcTotalDays(LocalDateTime start, LocalDateTime end) {
        if (start == null || end == null || !end.isAfter(start)) {
            return BigDecimal.valueOf(0.5);
        }
        long totalMinutes = 0;
        LocalDate cur = start.toLocalDate();
        LocalDate last = end.toLocalDate();
        while (!cur.isAfter(last)) {
            LocalDateTime dayStart = cur.atTime(9, 0);
            LocalDateTime dayEnd = cur.atTime(18, 0);
            LocalDateTime effStart = start.isAfter(dayStart) ? start : dayStart;
            LocalDateTime effEnd = end.isBefore(dayEnd) ? end : dayEnd;
            if (effEnd.isAfter(effStart)) {
                totalMinutes += java.time.Duration.between(effStart, effEnd).toMinutes();
            }
            cur = cur.plusDays(1);
        }
        BigDecimal days = BigDecimal.valueOf(totalMinutes)
                .divide(BigDecimal.valueOf(540), 1, RoundingMode.HALF_UP);
        if (days.compareTo(BigDecimal.valueOf(0.5)) < 0) {
            days = BigDecimal.valueOf(0.5);
        }
        return days;
    }

    @Override
    public void updateCert(Integer id, String medicalCertUrl) {
        if (id == null) throw new RuntimeException("请假申请ID不能为空");
        LeaveApply before = leaveApplyMapper.selectById(id);
        if (before == null) throw new RuntimeException("请假申请不存在");
        if (!"病假".equals(before.getLeaveType())) throw new RuntimeException("仅病假可上传诊断证明");
        ReentrantLock lock = getUserLock(before.getUserId());
        lock.lock();
        try {
            LeaveApply update = new LeaveApply();
            update.setId(id);
            update.setMedicalCertUrl(medicalCertUrl);
            update.setUpdateTime(LocalDateTime.now());
            leaveApplyMapper.update(update);
        } finally {
            lock.unlock();
        }
    }
}