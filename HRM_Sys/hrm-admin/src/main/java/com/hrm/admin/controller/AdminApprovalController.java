package com.hrm.admin.controller;

import com.hrm.common.config.GlobalConstant;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.*;
import com.hrm.common.mapper.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.Date;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/approval")
public class AdminApprovalController {

    private final OvertimeApplyMapper overtimeMapper;
    private final BusinessTripApplyMapper tripMapper;
    private final ApprovalFlowRecordMapper recordMapper;
    private final ApprovalFlowNodeMapper nodeMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysRoleMapper roleMapper;

    public AdminApprovalController(OvertimeApplyMapper overtimeMapper,
                                   BusinessTripApplyMapper tripMapper,
                                   ApprovalFlowRecordMapper recordMapper,
                                   ApprovalFlowNodeMapper nodeMapper,
                                   SysUserRoleMapper userRoleMapper,
                                   SysRoleMapper roleMapper) {
        this.overtimeMapper = overtimeMapper;
        this.tripMapper = tripMapper;
        this.recordMapper = recordMapper;
        this.nodeMapper = nodeMapper;
        this.userRoleMapper = userRoleMapper;
        this.roleMapper = roleMapper;
    }

    @GetMapping("/records")
    public ResponseResult<List<ApprovalFlowRecord>> getRecords(@RequestParam String applyType,
                                                                @RequestParam Long applyId) {
        return ResponseResult.success(recordMapper.selectByApply(applyType, applyId));
    }

    @PostMapping("/approve")
    @Transactional
    public ResponseResult<Void> approve(@RequestBody Map<String, Object> params) {
        String applyType = (String) params.get("applyType");
        Long applyId = Long.valueOf(params.get("applyId").toString());
        Long auditorId = Long.valueOf(params.get("auditorId").toString());
        String remark = (String) params.getOrDefault("remark", "");
        try {
            doApprove(applyType, applyId, auditorId, remark);
            return ResponseResult.success(null);
        } catch (RuntimeException e) {
            return ResponseResult.failure("500", e.getMessage());
        }
    }

    @PostMapping("/reject")
    @Transactional
    public ResponseResult<Void> reject(@RequestBody Map<String, Object> params) {
        String applyType = (String) params.get("applyType");
        Long applyId = Long.valueOf(params.get("applyId").toString());
        Long auditorId = Long.valueOf(params.get("auditorId").toString());
        String remark = (String) params.getOrDefault("remark", "");
        try {
            doReject(applyType, applyId, auditorId, remark);
            return ResponseResult.success(null);
        } catch (RuntimeException e) {
            return ResponseResult.failure("500", e.getMessage());
        }
    }

    private void doApprove(String applyType, Long applyId, Long auditorId, String remark) {
        ApplyHolder h = load(applyType, applyId);
        if (h == null) throw new RuntimeException("申请单不存在");

        validateAuditor(h, auditorId);

        Integer nextLevel = h.auditLevel != null ? h.auditLevel + 1 : 2;
        ApprovalFlowNode nextNode = null;
        Long nextAuditorId = null;

        if (h.templateId != null) {
            nextNode = nodeMapper.selectByTemplateAndSort(h.templateId, nextLevel);
            if (nextNode != null) {
                nextAuditorId = resolveAuditorId(nextNode);
            }
        }

        String afterStatus;
        if (nextNode == null || nextAuditorId == null) {
            afterStatus = "APPROVED";
            updateStatus(h, "APPROVED", null, null, null);
        } else {
            afterStatus = "PENDING";
            updateStatus(h, "PENDING", nextAuditorId, nextNode.getId(), nextLevel);
        }

        ApprovalFlowRecord rec = buildRecord(applyType, applyId, auditorId, "PASS", remark, afterStatus);
        recordMapper.insert(rec);
    }

    private void doReject(String applyType, Long applyId, Long auditorId, String remark) {
        if (remark == null || remark.trim().isEmpty()) {
            throw new RuntimeException("驳回申请必须填写理由");
        }
        ApplyHolder h = load(applyType, applyId);
        if (h == null) throw new RuntimeException("申请单不存在");

        validateAuditor(h, auditorId);
        updateStatus(h, "REJECTED", null, null, null);

        ApprovalFlowRecord rec = buildRecord(applyType, applyId, auditorId, "REJECT", remark, "REJECTED");
        recordMapper.insert(rec);
    }

    private void validateAuditor(ApplyHolder h, Long auditorId) {
        if (!"PENDING".equalsIgnoreCase(h.auditStatus)) {
            throw new RuntimeException("当前状态不可审批：" + h.auditStatus);
        }
        if (isAdminOrHr(auditorId)) {
            return;
        }
        if (h.currentAuditorId == null) {
            throw new RuntimeException("未指定审批人，无法审批");
        }
        if (!h.currentAuditorId.equals(auditorId)) {
            throw new RuntimeException("当前审批人不是您，无权审批");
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

    private ApprovalFlowRecord buildRecord(String applyType, Long applyId, Long auditorId,
                                            String action, String remark, String afterStatus) {
        ApprovalFlowRecord r = new ApprovalFlowRecord();
        r.setApplyType(applyType);
        r.setApplyId(applyId);
        r.setAuditorId(auditorId);
        r.setAction(action);
        r.setRemark(remark);
        r.setAfterStatus(afterStatus);
        r.setAuditTime(new Date());
        return r;
    }

    private void updateStatus(ApplyHolder h, String status, Long currentAuditorId,
                              Long currentNodeId, Integer auditLevel) {
        switch (h.type) {
            case "OVERTIME": {
                OvertimeApply o = new OvertimeApply();
                o.setId(h.id.intValue());
                o.setAuditStatus(status);
                o.setCurrentAuditorId(currentAuditorId != null ? currentAuditorId.intValue() : null);
                o.setCurrentNodeId(currentNodeId != null ? currentNodeId.intValue() : null);
                o.setAuditLevel(auditLevel);
                overtimeMapper.update(o);
                break;
            }
            case "TRIP": {
                BusinessTripApply t = new BusinessTripApply();
                t.setId(h.id);
                t.setAuditStatus(status);
                t.setCurrentAuditorId(currentAuditorId);
                t.setCurrentNodeId(currentNodeId);
                t.setAuditLevel(auditLevel);
                tripMapper.update(t);
                break;
            }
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
                if (userIds != null && !userIds.isEmpty()) return userIds.get(0);
            }
        }
        if (auditorRef != null) {
            try { return Long.valueOf(auditorRef); } catch (NumberFormatException ignored) {}
        }
        return null;
    }

    private ApplyHolder load(String applyType, Long applyId) {
        switch (applyType.toUpperCase()) {
            case "OVERTIME": {
                OvertimeApply o = overtimeMapper.selectById(applyId.intValue());
                if (o == null) return null;
                ApplyHolder h = new ApplyHolder();
                h.type = "OVERTIME";
                h.id = applyId;
                h.userId = o.getUserId() != null ? o.getUserId().longValue() : null;
                h.auditStatus = o.getAuditStatus();
                h.currentAuditorId = o.getCurrentAuditorId() != null ? o.getCurrentAuditorId().longValue() : null;
                h.currentNodeId = o.getCurrentNodeId() != null ? o.getCurrentNodeId().longValue() : null;
                h.auditLevel = o.getAuditLevel();
                h.templateId = o.getTemplateId() != null ? o.getTemplateId().longValue() : null;
                return h;
            }
            case "TRIP": {
                BusinessTripApply t = tripMapper.selectById(applyId);
                if (t == null) return null;
                ApplyHolder h = new ApplyHolder();
                h.type = "TRIP";
                h.id = applyId;
                h.userId = t.getUserId();
                h.auditStatus = t.getAuditStatus();
                h.currentAuditorId = t.getCurrentAuditorId();
                h.currentNodeId = t.getCurrentNodeId();
                h.auditLevel = t.getAuditLevel();
                h.templateId = t.getTemplateId();
                return h;
            }
            default: return null;
        }
    }

    private static class ApplyHolder {
        String type;
        Long id;
        Long userId;
        String auditStatus;
        Long currentAuditorId;
        Long currentNodeId;
        Integer auditLevel;
        Long templateId;
    }
}