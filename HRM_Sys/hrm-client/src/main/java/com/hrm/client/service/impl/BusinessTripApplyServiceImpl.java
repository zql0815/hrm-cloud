package com.hrm.client.service.impl;

import com.hrm.client.service.AttendanceService;
import com.hrm.client.service.BusinessTripApplyService;
import com.hrm.common.config.GlobalConstant;
import com.hrm.common.entity.*;
import com.hrm.common.mapper.BusinessTripApplyMapper;
import com.hrm.common.mapper.ClockRepairApplyMapper;
import com.hrm.common.mapper.LeaveApplyMapper;
import com.hrm.common.mapper.OvertimeApplyMapper;
import com.hrm.common.mapper.SysDeptMapper;
import com.hrm.common.mapper.SysRoleMapper;
import com.hrm.common.mapper.SysUserMapper;
import com.hrm.common.mapper.SysUserRoleMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class BusinessTripApplyServiceImpl implements BusinessTripApplyService {

    /** 单次出差天数上限：数据库 total_day 是 decimal(3,1)，最多只能存 99.9 */
    private static final int MAX_TRIP_DAYS = 60;

    private final BusinessTripApplyMapper mapper;
    private final AttendanceService attendanceService;
    private final LeaveApplyMapper leaveApplyMapper;
    private final OvertimeApplyMapper overtimeApplyMapper;
    private final ClockRepairApplyMapper clockRepairApplyMapper;
    private final SysUserMapper userMapper;
    private final SysDeptMapper deptMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;

    public BusinessTripApplyServiceImpl(BusinessTripApplyMapper mapper,
                                       AttendanceService attendanceService,
                                       LeaveApplyMapper leaveApplyMapper,
                                       OvertimeApplyMapper overtimeApplyMapper,
                                       ClockRepairApplyMapper clockRepairApplyMapper,
                                       SysUserMapper userMapper,
                                       SysDeptMapper deptMapper,
                                       SysRoleMapper roleMapper,
                                       SysUserRoleMapper userRoleMapper) {
        this.mapper = mapper;
        this.attendanceService = attendanceService;
        this.leaveApplyMapper = leaveApplyMapper;
        this.overtimeApplyMapper = overtimeApplyMapper;
        this.clockRepairApplyMapper = clockRepairApplyMapper;
        this.userMapper = userMapper;
        this.deptMapper = deptMapper;
        this.roleMapper = roleMapper;
        this.userRoleMapper = userRoleMapper;
    }

    @Override
    @Transactional
    public void add(BusinessTripApply apply) {
        validateTrip(apply, null);
        apply.setAuditStatus("PENDING");
        apply.setAuditLevel(1);
        apply.setTemplateId(null);
        apply.setCurrentNodeId(null);
        apply.setCurrentAuditorId(findFirstAuditor(apply.getUserId()));
        fillDerivedFields(apply);
        mapper.insert(apply);
    }

    private Long findFirstAuditor(Long applicantUserId) {
        if (applicantUserId == null) return findRoleFallback(GlobalConstant.ROLE_KEY_LEADER);
        SysUser applicant = userMapper.selectById(applicantUserId.intValue());
        if (applicant != null && applicant.getDeptId() != null) {
            SysDept dept = deptMapper.selectById(applicant.getDeptId());
            if (dept != null && dept.getLeaderId() != null) {
                return dept.getLeaderId();
            }
        }
        Long leader = findRoleFallback(GlobalConstant.ROLE_KEY_LEADER);
        if (leader != null) return leader;
        return findRoleFallback(GlobalConstant.ROLE_KEY_ADMIN);
    }

    private Long findRoleFallback(String roleKey) {
        SysRole role = roleMapper.selectByRoleKey(roleKey);
        if (role != null && role.getId() != null) {
            List<Long> userIds = userRoleMapper.selectUserIdsByRoleId(role.getId());
            if (userIds != null && !userIds.isEmpty()) {
                return userIds.get(0);
            }
        }
        return null;
    }

    private void fillDerivedFields(BusinessTripApply apply) {
        if (apply.getTotalDay() == null
                && apply.getStartTime() != null
                && apply.getEndTime() != null) {
            long days = java.time.temporal.ChronoUnit.DAYS.between(
                    apply.getStartTime().toLocalDate(),
                    apply.getEndTime().toLocalDate()) + 1;
            apply.setTotalDay(BigDecimal.valueOf(days));
        }

        if (apply.getHotelFee() != null || apply.getTransportFee() != null) {
            apply.setTotalFee(
                    (apply.getHotelFee() != null ? apply.getHotelFee() : BigDecimal.ZERO)
                            .add(apply.getTransportFee() != null ? apply.getTransportFee() : BigDecimal.ZERO)
            );
        }
    }

    private Long resolveAuditorId(ApprovalFlowNode node) {
        if (node == null) return null;
        String auditorType = node.getAuditorType();
        String auditorRef = node.getAuditorRef();

        if ("ROLE".equalsIgnoreCase(auditorType) && auditorRef != null) {
            SysRole role = roleMapper.selectByRoleKey(auditorRef);
            if (role != null && role.getId() != null) {
                List<Long> userIds = userRoleMapper.selectUserIdsByRoleId(role.getId());
                if (userIds != null && !userIds.isEmpty()) {
                    return userIds.get(0);
                }
            }
        }

        if (auditorRef != null) {
            try {
                return Long.valueOf(auditorRef);
            } catch (NumberFormatException ignored) {
            }
        }
        return null;
    }

    private Long findFallbackAuditorId() {
        for (String roleKey : new String[]{
                GlobalConstant.ROLE_KEY_ADMIN,
                GlobalConstant.ROLE_KEY_HR,
                GlobalConstant.ROLE_KEY_LEADER
        }) {
            SysRole role = roleMapper.selectByRoleKey(roleKey);
            if (role != null && role.getId() != null) {
                List<Long> userIds = userRoleMapper.selectUserIdsByRoleId(role.getId());
                if (userIds != null && !userIds.isEmpty()) {
                    return userIds.get(0);
                }
            }
        }
        return null;
    }

    @Override
    public void edit(BusinessTripApply apply) {
        BusinessTripApply before = mapper.selectById(apply.getId());
        if (before == null) {
            throw new RuntimeException("出差申请不存在");
        }
        if (!"PENDING".equalsIgnoreCase(before.getAuditStatus())) {
            throw new RuntimeException("仅待审批状态可编辑");
        }
        apply.setUserId(before.getUserId());
        apply.setAuditStatus(before.getAuditStatus());
        apply.setAuditLevel(before.getAuditLevel());
        apply.setCurrentNodeId(before.getCurrentNodeId());
        apply.setCurrentAuditorId(before.getCurrentAuditorId());
        validateTrip(apply, before.getId());
        fillDerivedFields(apply);
        mapper.update(apply);
        triggerRecalcIfStatusChanged(before, apply);
    }

    @Override
    public BusinessTripApply getById(Long id) {
        return mapper.selectById(id);
    }

    @Override
    public List<BusinessTripApply> getAll() {
        return mapper.selectAll();
    }

    @Override
    public void deleteById(Long id) {
        BusinessTripApply before = mapper.selectById(id);
        if (before == null) {
            throw new RuntimeException("出差申请不存在");
        }
        if (!"PENDING".equalsIgnoreCase(before.getAuditStatus())) {
            throw new RuntimeException("仅待审批状态可撤销");
        }
        mapper.deleteById(id);
        /* 出差单撤销后把这几天考勤重算一遍，避免留下出差工时残留 */
        recalcRange(before.getUserId(), before.getStartTime(), before.getEndTime());
    }

    @Override
    public List<BusinessTripApply> getMine(Long userId) {
        return mapper.selectByUserId(userId);
    }

    @Override
    public void archive(Long id) {
        BusinessTripApply apply = mapper.selectById(id);
        if (apply == null) throw new RuntimeException("出差申请不存在");
        if (!"approved".equalsIgnoreCase(apply.getAuditStatus())) {
            throw new RuntimeException("仅已审批通过的出差可以归档");
        }
        if (apply.getArchiveStatus() != null && apply.getArchiveStatus() == 1) {
            throw new RuntimeException("该出差已归档");
        }
        BusinessTripApply update = new BusinessTripApply();
        update.setId(id);
        update.setArchiveStatus(1);
        mapper.update(update);
    }

    @Override
    public void autoArchiveEndedTrips() {
        List<BusinessTripApply> ended = mapper.selectEndedButNotArchived();
        if (ended == null || ended.isEmpty()) return;
        for (BusinessTripApply apply : ended) {
            try {
                BusinessTripApply update = new BusinessTripApply();
                update.setId(apply.getId());
                update.setArchiveStatus(1);
                mapper.update(update);
            } catch (Exception ignored) {
            }
        }
    }

    @Override
    public List<BusinessTripApply> getPendingTripsReminder() {
        List<BusinessTripApply> all = mapper.selectAll();
        LocalDateTime threshold = LocalDateTime.now().minusHours(24);
        return all.stream()
                .filter(a -> "PENDING".equalsIgnoreCase(a.getAuditStatus()))
                .filter(a -> a.getCreateTime() != null && a.getCreateTime().isBefore(threshold))
                .filter(a -> a.getCurrentAuditorId() != null)
                .toList();
    }

    @Override
    public List<BusinessTripApply> getUpcomingTripReminder() {
        List<BusinessTripApply> all = mapper.selectAll();
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime soon = now.plusHours(24);
        return all.stream()
                .filter(a -> "approved".equalsIgnoreCase(a.getAuditStatus()))
                .filter(a -> a.getStartTime() != null && !a.getStartTime().isBefore(now) && a.getStartTime().isBefore(soon))
                .toList();
    }

    private void triggerRecalcIfStatusChanged(BusinessTripApply before, BusinessTripApply after) {
        if (before == null || after == null) return;
        String oldStatus = before.getAuditStatus();
        String newStatus = after.getAuditStatus();
        Long uid = after.getUserId();
        if ("approved".equalsIgnoreCase(newStatus) && !"approved".equalsIgnoreCase(oldStatus)) {
            recalcRange(uid, after.getStartTime(), after.getEndTime());
        } else if (!"approved".equalsIgnoreCase(newStatus) && "approved".equalsIgnoreCase(oldStatus)) {
            recalcRange(uid, before.getStartTime(), before.getEndTime());
        }
    }

    private void recalcRange(Long userId, LocalDateTime start, LocalDateTime end) {
        if (userId == null || start == null || end == null) return;
        LocalDate d1 = start.toLocalDate();
        LocalDate d2 = end.toLocalDate();
        for (LocalDate d = d1; !d.isAfter(d2); d = d.plusDays(1)) {
            try {
                attendanceService.recalcForUserAndDate(userId, d);
            } catch (Exception ignored) {
            }
        }
    }

    private void validateTrip(BusinessTripApply apply, Long excludeId) {
        if (apply.getUserId() == null) return;
        if (apply.getStartTime() == null) throw new RuntimeException("请选择出差开始时间");
        if (apply.getEndTime() == null) throw new RuntimeException("请选择出差结束时间");
        if (apply.getEndTime().isBefore(apply.getStartTime())) {
            throw new RuntimeException("结束时间不能早于开始时间");
        }
        // 出差已经结束就补不了（进行中的出差仍可补批，所以按结束日期判断）
        if (apply.getEndTime().toLocalDate().isBefore(LocalDate.now())) {
            throw new RuntimeException("这次出差已经结束，不能提交或重新提交");
        }
        // 防止把结束时间选到很远的年份，算出来的天数超出数据库 total_day(decimal(3,1)) 的范围
        if (apply.getStartTime().toLocalDate().plusDays(MAX_TRIP_DAYS).isBefore(apply.getEndTime().toLocalDate())) {
            throw new RuntimeException("单次出差最多 " + MAX_TRIP_DAYS + " 天，请拆分成多条申请");
        }

        List<BusinessTripApply> tripConflicts = mapper.selectOverlapByUserAndRange(
                apply.getUserId(), apply.getStartTime(), apply.getEndTime(), excludeId);
        if (tripConflicts != null && !tripConflicts.isEmpty()) {
            BusinessTripApply conflict = tripConflicts.get(0);
            String statusText = "PENDING".equalsIgnoreCase(conflict.getAuditStatus()) ? "待审批" : "已通过";
            throw new RuntimeException("出差时间与您已存在的" + statusText + "出差申请冲突（"
                    + conflict.getStartTime().toLocalDate() + " ~ " + conflict.getEndTime().toLocalDate() + "）");
        }

        List<LeaveApply> leaveConflicts = leaveApplyMapper.selectOverlapByUserAndRange(
                apply.getUserId().intValue(), apply.getStartTime(), apply.getEndTime(), null);
        if (leaveConflicts != null && !leaveConflicts.isEmpty()) {
            LeaveApply conflict = leaveConflicts.get(0);
            String statusText = "PENDING".equalsIgnoreCase(conflict.getAuditStatus()) ? "待审批" : "已通过";
            throw new RuntimeException("出差时间与您已存在的" + statusText + "请假申请冲突（"
                    + conflict.getStartTime().toLocalDate() + " ~ " + conflict.getEndTime().toLocalDate() + "）");
        }

        List<OvertimeApply> overtimeConflicts = overtimeApplyMapper.selectOverlapByUserAndRange(
                apply.getUserId().intValue(), apply.getStartTime(), apply.getEndTime(), null);
        if (overtimeConflicts != null && !overtimeConflicts.isEmpty()) {
            OvertimeApply conflict = overtimeConflicts.get(0);
            String statusText = "PENDING".equalsIgnoreCase(conflict.getAuditStatus()) ? "待审批" : "已通过";
            throw new RuntimeException("出差时间与您已存在的" + statusText + "加班申请冲突（"
                    + conflict.getStartTime().toLocalDate() + " ~ " + conflict.getEndTime().toLocalDate() + "）");
        }

        List<ClockRepairApply> repairConflicts = clockRepairApplyMapper.selectOverlapByUserAndRange(
                apply.getUserId(), apply.getStartTime(), apply.getEndTime(), null);
        if (repairConflicts != null && !repairConflicts.isEmpty()) {
            ClockRepairApply conflict = repairConflicts.get(0);
            String statusText = "PENDING".equalsIgnoreCase(conflict.getAuditStatus()) ? "待审批" : "已通过";
            throw new RuntimeException("出差时间与您已存在的" + statusText + "补卡申请冲突（"
                    + conflict.getTargetClockTime().toLocalDate() + " " + conflict.getTargetClockTime().toLocalTime() + "）");
        }
    }
}