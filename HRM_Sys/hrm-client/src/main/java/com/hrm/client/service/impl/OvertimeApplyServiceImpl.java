package com.hrm.client.service.impl;

import com.hrm.client.service.AttendanceService;
import com.hrm.client.service.OvertimeApplyService;
import com.hrm.common.config.GlobalConstant;
import com.hrm.common.entity.ApprovalFlowNode;
import com.hrm.common.entity.OvertimeApply;
import com.hrm.common.entity.SysRole;
import com.hrm.common.mapper.ApprovalFlowNodeMapper;
import com.hrm.common.mapper.OvertimeApplyMapper;
import com.hrm.common.mapper.SysRoleMapper;
import com.hrm.common.mapper.SysUserRoleMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class OvertimeApplyServiceImpl implements OvertimeApplyService {

    private static final String TEMPLATE_KEY = "OVERTIME";

    private final OvertimeApplyMapper overtimeApplyMapper;
    private final AttendanceService attendanceService;
    private final ApprovalFlowNodeMapper nodeMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;

    public OvertimeApplyServiceImpl(OvertimeApplyMapper overtimeApplyMapper,
                                    AttendanceService attendanceService,
                                    ApprovalFlowNodeMapper nodeMapper,
                                    SysRoleMapper roleMapper,
                                    SysUserRoleMapper userRoleMapper) {
        this.overtimeApplyMapper = overtimeApplyMapper;
        this.attendanceService = attendanceService;
        this.nodeMapper = nodeMapper;
        this.roleMapper = roleMapper;
        this.userRoleMapper = userRoleMapper;
    }

    @Override
    public void add(OvertimeApply overtimeApply) {
        overtimeApply.setAuditStatus("PENDING");
        overtimeApply.setAuditLevel(1);

        ApprovalFlowNode firstNode = nodeMapper.selectFirstByTemplateKey(TEMPLATE_KEY);
        if (firstNode != null) {
            overtimeApply.setTemplateId(firstNode.getTemplateId() != null ? firstNode.getTemplateId().intValue() : null);
            overtimeApply.setCurrentNodeId(firstNode.getId() != null ? firstNode.getId().intValue() : null);
            Long auditorId = resolveAuditorId(firstNode);
            overtimeApply.setCurrentAuditorId(auditorId != null ? auditorId.intValue() : null);
        } else {
            overtimeApply.setCurrentAuditorId(findFallbackAuditorId());
        }

        overtimeApplyMapper.insert(overtimeApply);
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

    private Integer findFallbackAuditorId() {
        for (String roleKey : new String[]{
                GlobalConstant.ROLE_KEY_ADMIN,
                GlobalConstant.ROLE_KEY_HR,
                GlobalConstant.ROLE_KEY_LEADER
        }) {
            SysRole role = roleMapper.selectByRoleKey(roleKey);
            if (role != null && role.getId() != null) {
                List<Long> userIds = userRoleMapper.selectUserIdsByRoleId(role.getId());
                if (userIds != null && !userIds.isEmpty()) {
                    return userIds.get(0).intValue();
                }
            }
        }
        return null;
    }

    @Override
    public void edit(OvertimeApply overtimeApply) {
        OvertimeApply before = overtimeApplyMapper.selectById(overtimeApply.getId());
        overtimeApplyMapper.update(overtimeApply);
        triggerRecalcIfStatusChanged(before, overtimeApply);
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
        overtimeApplyMapper.deleteById(id);
        if (before != null && "approved".equalsIgnoreCase(before.getAuditStatus())) {
            recalcRange(before.getUserId(), before.getStartTime(), before.getEndTime());
        }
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

    private void recalcRange(Integer userId, java.time.LocalDateTime start, java.time.LocalDateTime end) {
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
}