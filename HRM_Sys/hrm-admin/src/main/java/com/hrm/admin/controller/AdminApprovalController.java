package com.hrm.admin.controller;

import com.hrm.common.config.GlobalConstant;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.*;
import com.hrm.common.mapper.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/approval")
public class AdminApprovalController {

    private static final String CLIENT_BASE = "http://localhost:8080";

    private final OvertimeApplyMapper overtimeMapper;
    private final BusinessTripApplyMapper tripMapper;
    private final ClockRepairApplyMapper clockMapper;
    private final LeaveApplyMapper leaveMapper;
    private final ResignationApplyMapper resignationMapper;
    private final ApprovalFlowRecordMapper recordMapper;
    private final ApprovalFlowNodeMapper nodeMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysRoleMapper roleMapper;
    private final SysDeptMapper deptMapper;
    private final SysUserMapper userMapper;
    private final RestTemplate restTemplate;

    public AdminApprovalController(OvertimeApplyMapper overtimeMapper,
                                   BusinessTripApplyMapper tripMapper,
                                   ClockRepairApplyMapper clockMapper,
                                   LeaveApplyMapper leaveMapper,
                                   ResignationApplyMapper resignationMapper,
                                   ApprovalFlowRecordMapper recordMapper,
                                   ApprovalFlowNodeMapper nodeMapper,
                                   SysUserRoleMapper userRoleMapper,
                                   SysRoleMapper roleMapper,
                                   SysDeptMapper deptMapper,
                                   SysUserMapper userMapper,
                                   RestTemplate restTemplate) {
        this.overtimeMapper = overtimeMapper;
        this.tripMapper = tripMapper;
        this.clockMapper = clockMapper;
        this.leaveMapper = leaveMapper;
        this.resignationMapper = resignationMapper;
        this.recordMapper = recordMapper;
        this.nodeMapper = nodeMapper;
        this.userRoleMapper = userRoleMapper;
        this.roleMapper = roleMapper;
        this.deptMapper = deptMapper;
        this.userMapper = userMapper;
        this.restTemplate = restTemplate;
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
            String finalStatus = resolveStatus(applyType, applyId);
            if ("approved".equals(finalStatus)) {
                Long receiverId = resolveApplicant(applyType, applyId);
                if (receiverId != null) notifyClient(receiverId, auditorId, applyType, applyId, "APPROVE", remark);
            }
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
            Long receiverId = resolveApplicant(applyType, applyId);
            if (receiverId != null) notifyClient(receiverId, auditorId, applyType, applyId, "REJECT", remark);
            return ResponseResult.success(null);
        } catch (RuntimeException e) {
            return ResponseResult.failure("500", e.getMessage());
        }
    }

    private String resolveStatus(String applyType, Long applyId) {
        ApplyHolder h = load(applyType, applyId);
        return h != null ? h.auditStatus : null;
    }

    private Long resolveApplicant(String applyType, Long applyId) {
        ApplyHolder h = load(applyType, applyId);
        return h != null ? h.userId : null;
    }

    private void notifyClient(Long receiverId, Long auditorId, String applyType,
                               Long applyId, String action, String remark) {
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("receiverId", receiverId);
            body.put("senderId", auditorId);
            String typeLabel = typeLabel(applyType);
            String actionLabel = "APPROVE".equals(action) ? "已通过" : "已驳回";
            String title = typeLabel + "申请" + actionLabel;
            body.put("title", title);
            body.put("content", "审批人：" + userName(auditorId) + "。"
                    + (remark != null && !remark.trim().isEmpty() ? "审批意见：" + remark : ""));
            body.put("msgType", "APPROVE".equals(action) ? "APPROVE" : "REJECT");
            body.put("bizType", applyType);
            body.put("bizId", applyId);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            String url = CLIENT_BASE + "/message/internal/notify";
            System.out.println("[NOTIFY] 发送通知 -> userId=" + receiverId + " url=" + url + " body=" + body);
            restTemplate.postForEntity(url, new HttpEntity<>(body, headers), String.class);
            System.out.println("[NOTIFY] 通知发送成功 userId=" + receiverId);
        } catch (Exception e) {
            System.err.println("[NOTIFY] 通知发送失败 userId=" + receiverId + " error=" + e.getMessage());
            e.printStackTrace();
        }
    }

    private String typeLabel(String applyType) {
        if (applyType == null) return "申请";
        switch (applyType.toUpperCase()) {
            case "OVERTIME": return "加班";
            case "TRIP": return "出差";
            case "LEAVE": return "请假";
            case "CLOCK_REPAIR": return "补卡";
            default: return "申请";
        }
    }

    private String userName(Long userId) {
        if (userId == null) return "管理员";
        SysUser u = userMapper.selectById(userId.intValue());
        return u != null && u.getRealName() != null ? u.getRealName() : "管理员";
    }

    private void doApprove(String applyType, Long applyId, Long auditorId, String remark) {
        ApplyHolder h = load(applyType, applyId);
        if (h == null) throw new RuntimeException("申请单不存在");

        validateAuditor(h, auditorId);

        String oldStatus = h.auditStatus;

        Integer nextLevel = h.auditLevel != null ? h.auditLevel + 1 : 2;
        ApprovalFlowNode nextNode = null;
        Long nextAuditorId = null;

        if (h.templateId != null) {
            nextNode = nodeMapper.selectByTemplateAndSort(h.templateId, nextLevel);
            if (nextNode != null) {
                nextAuditorId = resolveAuditorId(nextNode, h.userId);
            }
        }

        String afterStatus;
        if (nextNode == null || nextAuditorId == null) {
            afterStatus = "approved";
            updateStatus(h, "approved", null, null, null);
        } else {
            afterStatus = "pending";
            updateStatus(h, "pending", nextAuditorId, nextNode.getId(), nextLevel);
        }

        ApprovalFlowRecord rec = buildRecord(applyType, applyId, auditorId, "PASS", remark, afterStatus);
        recordMapper.insert(rec);

        triggerClockRecalcIfNeeded(h, oldStatus, afterStatus);

        if ("RESIGNATION".equalsIgnoreCase(applyType) && "approved".equalsIgnoreCase(afterStatus)) {
            executeResignation(h.userId, h.expectLeaveDate);
        }
    }

    private void doReject(String applyType, Long applyId, Long auditorId, String remark) {
        if (remark == null || remark.trim().isEmpty()) {
            throw new RuntimeException("驳回申请必须填写理由");
        }
        ApplyHolder h = load(applyType, applyId);
        if (h == null) throw new RuntimeException("申请单不存在");
        if (remark == null || remark.trim().isEmpty()) {
            throw new RuntimeException("驳回申请必须填写审批意见");
        }

        validateAuditor(h, auditorId);

        String oldStatus = h.auditStatus;
        updateStatus(h, "rejected", null, null, null);

        ApprovalFlowRecord rec = buildRecord(applyType, applyId, auditorId, "REJECT", remark, "rejected");
        recordMapper.insert(rec);

        triggerClockRecalcIfNeeded(h, oldStatus, "rejected");
    }

    private void executeResignation(Long userId, LocalDate expectLeaveDate) {
        if (userId == null) return;
        SysUser user = userMapper.selectById(userId.intValue());
        if (user == null) return;
        SysUser update = new SysUser();
        update.setId(user.getId());
        update.setStatus(0);
        update.setResignDate(expectLeaveDate != null ? expectLeaveDate : LocalDate.now());
        userMapper.updateById(update);
    }

    private void triggerClockRecalcIfNeeded(ApplyHolder h, String oldStatus, String newStatus) {
        if (h.userId == null) return;
        boolean wasApproved = "approved".equalsIgnoreCase(oldStatus);
        boolean nowApproved = "approved".equalsIgnoreCase(newStatus);
        if (wasApproved == nowApproved) return;

        switch (h.type.toUpperCase()) {
            case "CLOCK_REPAIR": {
                if (h.targetClockTime == null) return;
                try {
                    LocalDate date = h.targetClockTime.toLocalDate();
                    String url = CLIENT_BASE + "/attendance/recalc?userId=" + h.userId + "&date=" + date;
                    restTemplate.postForEntity(url, null, String.class);
                } catch (Exception ignored) {}
                break;
            }
            case "OVERTIME":
            case "TRIP":
            case "LEAVE": {
                if (h.startTime == null || h.endTime == null) return;
                try {
                    LocalDate start = h.startTime.toLocalDate();
                    LocalDate end = h.endTime.toLocalDate();
                    for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
                        String url = CLIENT_BASE + "/attendance/recalc?userId=" + h.userId + "&date=" + d;
                        restTemplate.postForEntity(url, null, String.class);
                    }
                } catch (Exception ignored) {}
                break;
            }
            default: break;
        }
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
        r.setAuditTime(LocalDateTime.now());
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
            case "CLOCK_REPAIR": {
                ClockRepairApply c = new ClockRepairApply();
                c.setId(h.id);
                c.setAuditStatus(status);
                c.setCurrentAuditorId(currentAuditorId);
                c.setCurrentNodeId(currentNodeId);
                c.setAuditLevel(auditLevel);
                clockMapper.update(c);
                break;
            }
            case "LEAVE": {
                LeaveApply l = new LeaveApply();
                l.setId(h.id.intValue());
                l.setAuditStatus(status);
                l.setCurrentAuditorId(currentAuditorId != null ? currentAuditorId.intValue() : null);
                l.setCurrentNodeId(currentNodeId != null ? currentNodeId.intValue() : null);
                l.setAuditLevel(auditLevel);
                leaveMapper.update(l);
                break;
            }
            case "RESIGNATION": {
                ResignationApply r = new ResignationApply();
                r.setId(h.id);
                r.setAuditStatus(status);
                r.setCurrentAuditorId(currentAuditorId);
                r.setCurrentNodeId(currentNodeId);
                r.setAuditLevel(auditLevel);
                resignationMapper.update(r);
                break;
            }
        }
    }

    private Long resolveAuditorId(ApprovalFlowNode node, Long applicantUserId) {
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
        if ("DEPT_LEADER".equalsIgnoreCase(auditorType) && applicantUserId != null) {
            SysUser u = userMapper.selectById(applicantUserId.intValue());
            if (u != null && u.getDeptId() != null) {
                SysDept d = deptMapper.selectById(u.getDeptId());
                if (d != null && d.getLeaderId() != null) return d.getLeaderId();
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
                h.startTime = o.getStartTime();
                h.endTime = o.getEndTime();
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
                h.startTime = t.getStartTime();
                h.endTime = t.getEndTime();
                return h;
            }
            case "CLOCK_REPAIR": {
                ClockRepairApply c = clockMapper.selectById(applyId);
                if (c == null) return null;
                ApplyHolder h = new ApplyHolder();
                h.type = "CLOCK_REPAIR";
                h.id = applyId;
                h.userId = c.getUserId();
                h.auditStatus = c.getAuditStatus();
                h.currentAuditorId = c.getCurrentAuditorId();
                h.currentNodeId = c.getCurrentNodeId();
                h.auditLevel = c.getAuditLevel();
                h.templateId = c.getTemplateId();
                h.targetClockTime = c.getTargetClockTime();
                return h;
            }
            case "LEAVE": {
                LeaveApply l = leaveMapper.selectById(applyId.intValue());
                if (l == null) return null;
                ApplyHolder h = new ApplyHolder();
                h.type = "LEAVE";
                h.id = applyId;
                h.userId = l.getUserId() != null ? l.getUserId().longValue() : null;
                h.auditStatus = l.getAuditStatus();
                h.currentAuditorId = l.getCurrentAuditorId() != null ? l.getCurrentAuditorId().longValue() : null;
                h.currentNodeId = l.getCurrentNodeId() != null ? l.getCurrentNodeId().longValue() : null;
                h.auditLevel = l.getAuditLevel();
                h.templateId = l.getTemplateId() != null ? l.getTemplateId().longValue() : null;
                h.startTime = l.getStartTime();
                h.endTime = l.getEndTime();
                return h;
            }
            case "RESIGNATION": {
                ResignationApply r = resignationMapper.selectById(applyId);
                if (r == null) return null;
                ApplyHolder h = new ApplyHolder();
                h.type = "RESIGNATION";
                h.id = applyId;
                h.userId = r.getUserId();
                h.auditStatus = r.getAuditStatus();
                h.currentAuditorId = r.getCurrentAuditorId();
                h.currentNodeId = r.getCurrentNodeId();
                h.auditLevel = r.getAuditLevel();
                h.templateId = r.getTemplateId();
                h.expectLeaveDate = r.getExpectLeaveDate();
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
        LocalDateTime targetClockTime;
        LocalDateTime startTime;
        LocalDateTime endTime;
        LocalDate expectLeaveDate;
    }
}