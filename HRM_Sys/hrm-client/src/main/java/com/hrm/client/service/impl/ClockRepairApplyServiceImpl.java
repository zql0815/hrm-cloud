package com.hrm.client.service.impl;

import com.hrm.client.service.ApprovalFlowService;
import com.hrm.client.service.AttendanceService;
import com.hrm.client.service.ClockRepairApplyService;
import com.hrm.common.config.GlobalConstant;
import com.hrm.common.entity.*;
import com.hrm.common.mapper.ClockRepairApplyMapper;
import com.hrm.common.mapper.SysRoleMapper;
import com.hrm.common.mapper.SysUserRoleMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class ClockRepairApplyServiceImpl implements ClockRepairApplyService {

    private static final String TEMPLATE_KEY = "CLOCK_REPAIR";
    private static final String APPLY_TYPE = "CLOCK_REPAIR";

    private final ClockRepairApplyMapper applyMapper;
    private final AttendanceService attendanceService;
    private final ApprovalFlowService flowService;
    private final SysUserRoleMapper userRoleMapper;
    private final SysRoleMapper roleMapper;

    public ClockRepairApplyServiceImpl(ClockRepairApplyMapper applyMapper,
                                       AttendanceService attendanceService,
                                       ApprovalFlowService flowService,
                                       SysUserRoleMapper userRoleMapper,
                                       SysRoleMapper roleMapper) {
        this.applyMapper = applyMapper;
        this.attendanceService = attendanceService;
        this.flowService = flowService;
        this.userRoleMapper = userRoleMapper;
        this.roleMapper = roleMapper;
    }

    @Override
    @Transactional
    public void add(ClockRepairApply apply) {
        ApprovalFlowTemplate tpl = flowService.getTemplate(TEMPLATE_KEY);
        if (tpl == null) {
            throw new RuntimeException("未配置补卡审批流程模板(template_key=" + TEMPLATE_KEY + ")");
        }
        ApprovalFlowNode firstNode = flowService.getFirstNode(TEMPLATE_KEY);
        if (firstNode == null) {
            throw new RuntimeException("补卡审批流程未配置任何节点");
        }
        Long auditorId = flowService.resolveAuditorId(firstNode, apply.getUserId());
        if (auditorId == null) {
            throw new RuntimeException("无法解析第一个审批节点的审批人，请检查流程配置（节点类型、部门负责人、角色绑定）");
        }
        apply.setTemplateId(tpl.getId());
        apply.setCurrentNodeId(firstNode.getId());
        apply.setCurrentAuditorId(auditorId);
        apply.setAuditLevel(1);
        apply.setAuditStatus("pending");
        applyMapper.insert(apply);

        ApprovalFlowRecord rec = new ApprovalFlowRecord();
        rec.setApplyType(APPLY_TYPE);
        rec.setApplyId(apply.getId());
        rec.setNodeId(firstNode.getId());
        rec.setSort(firstNode.getSort());
        rec.setAuditorId(apply.getUserId());
        rec.setAction("SUBMIT");
        rec.setAfterStatus("pending");
        rec.setAuditTime(LocalDateTime.now());
        flowService.insertRecord(rec);
    }

    @Override
    @Transactional
    public void edit(ClockRepairApply apply) {
        ClockRepairApply before = applyMapper.selectById(apply.getId());
        applyMapper.update(apply);

        ApprovalFlowRecord rec = new ApprovalFlowRecord();
        rec.setApplyType(APPLY_TYPE);
        rec.setApplyId(apply.getId());
        rec.setNodeId(before != null ? before.getCurrentNodeId() : null);
        rec.setSort(before != null && before.getAuditLevel() != null ? before.getAuditLevel() : 1);
        rec.setAuditorId(before != null ? before.getUserId() : null);
        rec.setAction("REEDIT");
        rec.setAfterStatus(before != null ? before.getAuditStatus() : "pending");
        rec.setAuditTime(LocalDateTime.now());
        flowService.insertRecord(rec);

        triggerRecalcIfStatusChanged(before, apply);
    }

    @Override
    public ClockRepairApply getById(Long id) {
        return applyMapper.selectById(id);
    }

    @Override
    public List<ClockRepairApply> getMine(Long userId) {
        return applyMapper.selectByUserId(userId);
    }

    @Override
    public List<ClockRepairApply> getAll() {
        return applyMapper.selectAll();
    }

    @Override
    @Transactional
    public void updateAuditStatus(Long id, String auditStatus, Long auditorId) {
        ClockRepairApply apply = applyMapper.selectById(id);
        if (apply == null) throw new RuntimeException("补卡申请不存在");
        if (auditorId == null) throw new RuntimeException("缺少操作人ID(auditorId)");

        String action = normalizeAction(auditStatus);

        if ("WITHDRAW".equals(action)) {
            Long uid = apply.getUserId();
            if (uid == null || !auditorId.equals(uid)) {
                throw new RuntimeException("只有申请人本人可以撤销");
            }
            handleWithdraw(apply, auditorId);
            return;
        }

        Long curAuditor = apply.getCurrentAuditorId();
        if (!isAdminOrHr(auditorId)) {
            if (curAuditor == null || !curAuditor.equals(auditorId)) {
                throw new RuntimeException("无审批权限");
            }
        }

        if ("PASS".equals(action)) {
            handlePass(apply, auditorId);
        } else if ("REJECT".equals(action)) {
            handleReject(apply, auditorId);
        } else {
            throw new RuntimeException("未知的审批操作: " + auditStatus);
        }
    }

    @Override
    @Transactional
    public void transfer(Long id, Long fromAuditorId, Long toAuditorId) {
        if (toAuditorId == null) throw new RuntimeException("缺少转办目标人ID(transferTo)");
        ClockRepairApply apply = applyMapper.selectById(id);
        if (apply == null) throw new RuntimeException("补卡申请不存在");
        Long curAuditor = apply.getCurrentAuditorId();
        if (curAuditor == null || !curAuditor.equals(fromAuditorId)) {
            throw new RuntimeException("当前操作人不是审批人，无法转办");
        }

        ApprovalFlowRecord rec = new ApprovalFlowRecord();
        rec.setApplyType(APPLY_TYPE);
        rec.setApplyId(apply.getId());
        rec.setNodeId(apply.getCurrentNodeId());
        rec.setSort(apply.getAuditLevel());
        rec.setAuditorId(fromAuditorId);
        rec.setAction("TRANSFER");
        rec.setAfterStatus("pending");
        rec.setTransferTo(toAuditorId);
        rec.setAuditTime(LocalDateTime.now());
        flowService.insertRecord(rec);

        ClockRepairApply update = new ClockRepairApply();
        update.setId(id);
        update.setCurrentAuditorId(toAuditorId);
        applyMapper.update(update);
    }

    private void handlePass(ClockRepairApply apply, Long auditorId) {
        ApprovalFlowRecord rec = new ApprovalFlowRecord();
        rec.setApplyType(APPLY_TYPE);
        rec.setApplyId(apply.getId());
        rec.setNodeId(apply.getCurrentNodeId());
        rec.setSort(apply.getAuditLevel());
        rec.setAuditorId(auditorId);
        rec.setAction("PASS");

        ApprovalFlowNode next = flowService.getNextNode(apply.getTemplateId(), apply.getAuditLevel());
        ClockRepairApply update = new ClockRepairApply();
        update.setId(apply.getId());

        if (next != null) {
            Long nextAuditor = flowService.resolveAuditorId(next, apply.getUserId());
            if (nextAuditor == null) {
                throw new RuntimeException("下一审批节点「" + next.getNodeName() + "」无法解析审批人，请检查流程配置");
            }
            update.setCurrentNodeId(next.getId());
            update.setCurrentAuditorId(nextAuditor);
            update.setAuditLevel(next.getSort());
            rec.setAfterStatus("pending");
        } else {
            update.setAuditStatus("approved");
            update.setCurrentNodeId(null);
            update.setCurrentAuditorId(null);
            rec.setAfterStatus("approved");
        }

        rec.setAuditTime(LocalDateTime.now());
        flowService.insertRecord(rec);

        ClockRepairApply beforeSnapshot = new ClockRepairApply();
        beforeSnapshot.setAuditStatus(apply.getAuditStatus());
        ClockRepairApply afterSnapshot = new ClockRepairApply();
        afterSnapshot.setAuditStatus(update.getAuditStatus() != null ? update.getAuditStatus() : "pending");

        applyMapper.update(update);
        triggerRecalcIfStatusChanged(apply, afterSnapshot);
    }

    private void handleReject(ClockRepairApply apply, Long auditorId) {
        ApprovalFlowRecord rec = new ApprovalFlowRecord();
        rec.setApplyType(APPLY_TYPE);
        rec.setApplyId(apply.getId());
        rec.setNodeId(apply.getCurrentNodeId());
        rec.setSort(apply.getAuditLevel());
        rec.setAuditorId(auditorId);
        rec.setAction("REJECT");
        rec.setAfterStatus("rejected");
        rec.setAuditTime(LocalDateTime.now());
        flowService.insertRecord(rec);

        ClockRepairApply update = new ClockRepairApply();
        update.setId(apply.getId());
        update.setAuditStatus("rejected");
        update.setCurrentNodeId(null);
        update.setCurrentAuditorId(null);
        applyMapper.update(update);

        ClockRepairApply afterSnapshot = new ClockRepairApply();
        afterSnapshot.setAuditStatus("rejected");
        triggerRecalcIfStatusChanged(apply, afterSnapshot);
    }

    private void handleWithdraw(ClockRepairApply apply, Long auditorId) {
        ApprovalFlowRecord rec = new ApprovalFlowRecord();
        rec.setApplyType(APPLY_TYPE);
        rec.setApplyId(apply.getId());
        rec.setNodeId(apply.getCurrentNodeId());
        rec.setSort(apply.getAuditLevel());
        rec.setAuditorId(auditorId);
        rec.setAction("WITHDRAW");
        rec.setAfterStatus("cancelled");
        rec.setAuditTime(LocalDateTime.now());
        flowService.insertRecord(rec);

        ClockRepairApply update = new ClockRepairApply();
        update.setId(apply.getId());
        update.setAuditStatus("cancelled");
        update.setCurrentNodeId(null);
        update.setCurrentAuditorId(null);
        applyMapper.update(update);

        ClockRepairApply afterSnapshot = new ClockRepairApply();
        afterSnapshot.setAuditStatus("cancelled");
        triggerRecalcIfStatusChanged(apply, afterSnapshot);
    }

    private String normalizeAction(String auditStatus) {
        if (auditStatus == null) return null;
        String s = auditStatus.toLowerCase().trim();
        switch (s) {
            case "approved": case "pass": case "1": return "PASS";
            case "rejected": case "reject": case "2": return "REJECT";
            case "-1": case "cancelled": case "withdraw": case "revoke": return "WITHDRAW";
            default: return s.toUpperCase();
        }
    }

    private void triggerRecalcIfStatusChanged(ClockRepairApply before, ClockRepairApply after) {
        if (before == null || before.getUserId() == null || before.getTargetClockTime() == null) return;
        String oldStatus = before.getAuditStatus();
        String newStatus = after.getAuditStatus();
        Long uid = before.getUserId();
        LocalDate date = before.getTargetClockTime().toLocalDate();
        if ("approved".equalsIgnoreCase(newStatus) && !"approved".equalsIgnoreCase(oldStatus)) {
            try { attendanceService.recalcForUserAndDate(uid, date); } catch (Exception ignored) {}
        } else if (!"approved".equalsIgnoreCase(newStatus) && "approved".equalsIgnoreCase(oldStatus)) {
            try { attendanceService.recalcForUserAndDate(uid, date); } catch (Exception ignored) {}
        }
    }

    private boolean isAdminOrHr(Long userId) {
        if (userId == null) return false;
        List<Long> roleIds = userRoleMapper.selectRoleIdsByUserId(userId);
        if (roleIds == null || roleIds.isEmpty()) return false;
        for (Long roleId : roleIds) {
            SysRole role = roleMapper.selectById(roleId);
            if (role != null && role.getRoleKey() != null) {
                String key = role.getRoleKey().toLowerCase();
                if (GlobalConstant.ROLE_KEY_ADMIN.equalsIgnoreCase(key)
                        || GlobalConstant.ROLE_KEY_HR.equalsIgnoreCase(key)) {
                    return true;
                }
            }
        }
        return false;
    }
}