package com.hrm.client.service.impl;

import com.hrm.client.service.ResignationApplyService;
import com.hrm.common.config.GlobalConstant;
import com.hrm.common.entity.*;
import com.hrm.common.mapper.*;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.List;

@Service
public class ResignationApplyServiceImpl implements ResignationApplyService {

    private static final String TEMPLATE_KEY = "RESIGNATION";
    private static final int FORMAL_RESIGN_DAYS = 15;
    private static final int PROBATION_RESIGN_DAYS = 3;
    private static final int RESUBMIT_COOLDOWN_DAYS = 7;

    private final ResignationApplyMapper resignationMapper;
    private final ApprovalFlowNodeMapper nodeMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysUserMapper userMapper;
    private final SysDeptMapper deptMapper;
    private final BusinessTripApplyMapper tripMapper;
    private final BusinessTripReimburseMapper reimburseMapper;
    private final LeaveApplyMapper leaveMapper;
    private final OvertimeApplyMapper overtimeMapper;

    public ResignationApplyServiceImpl(ResignationApplyMapper resignationMapper,
                                       ApprovalFlowNodeMapper nodeMapper,
                                       SysRoleMapper roleMapper,
                                       SysUserRoleMapper userRoleMapper,
                                       SysUserMapper userMapper,
                                       SysDeptMapper deptMapper,
                                       BusinessTripApplyMapper tripMapper,
                                       BusinessTripReimburseMapper reimburseMapper,
                                       LeaveApplyMapper leaveMapper,
                                       OvertimeApplyMapper overtimeMapper) {
        this.resignationMapper = resignationMapper;
        this.nodeMapper = nodeMapper;
        this.roleMapper = roleMapper;
        this.userRoleMapper = userRoleMapper;
        this.userMapper = userMapper;
        this.deptMapper = deptMapper;
        this.tripMapper = tripMapper;
        this.reimburseMapper = reimburseMapper;
        this.leaveMapper = leaveMapper;
        this.overtimeMapper = overtimeMapper;
    }

    @Override
    public void add(ResignationApply resignationApply) {
        SysUser user = validateUserActive(resignationApply.getUserId());
        validateNoPendingApply(resignationApply.getUserId());
        validateResubmitCooldown(resignationApply.getUserId());
        validateFields(resignationApply);
        validateAdvanceNotice(resignationApply, user);
        validateNoOutstandingBusiness(resignationApply.getUserId());

        if (resignationApply.getApplyDate() == null) {
            resignationApply.setApplyDate(LocalDate.now());
        }

        resignationApply.setAuditStatus("PENDING");
        resignationApply.setAuditLevel(1);
        resignationApply.setCreateTime(LocalDateTime.now());

        ApprovalFlowNode firstNode = nodeMapper.selectFirstByTemplateKey(TEMPLATE_KEY);
        if (firstNode != null) {
            resignationApply.setTemplateId(firstNode.getTemplateId());
            resignationApply.setCurrentNodeId(firstNode.getId());
            Long auditorId = resolveAuditorId(firstNode, resignationApply.getUserId());
            resignationApply.setCurrentAuditorId(auditorId);
        } else {
            resignationApply.setCurrentAuditorId(findFallbackAuditorId());
        }

        resignationMapper.insert(resignationApply);
    }

    @Override
    public void edit(ResignationApply resignationApply) {
        ResignationApply before = resignationMapper.selectById(resignationApply.getId());
        if (before == null) {
            throw new RuntimeException("离职申请不存在");
        }
        if (!"PENDING".equalsIgnoreCase(before.getAuditStatus())) {
            throw new RuntimeException("仅待审批状态可编辑");
        }
        SysUser user = validateUserActive(before.getUserId());

        resignationApply.setUserId(before.getUserId());
        resignationApply.setAuditStatus(before.getAuditStatus());
        resignationApply.setAuditLevel(before.getAuditLevel());
        resignationApply.setCurrentNodeId(before.getCurrentNodeId());
        resignationApply.setCurrentAuditorId(before.getCurrentAuditorId());
        resignationApply.setApplyDate(before.getApplyDate() != null ? before.getApplyDate() : LocalDate.now());

        validateFields(resignationApply);
        validateAdvanceNotice(resignationApply, user);
        validateNoOutstandingBusiness(before.getUserId());

        resignationMapper.update(resignationApply);
    }

    @Override
    public ResignationApply getById(Long id) {
        return resignationMapper.selectById(id);
    }

    @Override
    public List<ResignationApply> getMine(Long userId) {
        return resignationMapper.selectByUserId(userId);
    }

    @Override
    public List<ResignationApply> getAll() {
        return resignationMapper.selectAll();
    }

    @Override
    public void cancel(Long id) {
        ResignationApply before = resignationMapper.selectById(id);
        if (before == null) {
            throw new RuntimeException("离职申请不存在");
        }
        if (!"PENDING".equalsIgnoreCase(before.getAuditStatus())) {
            throw new RuntimeException("仅待审批状态可撤回");
        }
        resignationMapper.deleteById(id);
    }

    private SysUser validateUserActive(Long userId) {
        if (userId == null) {
            throw new RuntimeException("申请人不能为空");
        }
        SysUser user = userMapper.selectById(userId.intValue());
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        if (user.getIsDeleted() != null && user.getIsDeleted() == 1) {
            throw new RuntimeException("用户已被删除");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new RuntimeException("账号已停用，无法提交离职申请");
        }
        if (user.getResignDate() != null && !user.getResignDate().isAfter(LocalDate.now())) {
            throw new RuntimeException("员工已离职，无法提交离职申请");
        }
        return user;
    }

    private void validateNoPendingApply(Long userId) {
        if (userId == null) return;
        List<ResignationApply> exists = resignationMapper.selectByUserId(userId);
        for (ResignationApply r : exists) {
            if ("PENDING".equalsIgnoreCase(r.getAuditStatus())) {
                throw new RuntimeException("您已存在待审批的离职申请，不可重复提交");
            }
            if ("approved".equalsIgnoreCase(r.getAuditStatus())) {
                throw new RuntimeException("您已有审批通过的离职申请，无法再次申请");
            }
        }
    }

    private void validateResubmitCooldown(Long userId) {
        if (userId == null) return;
        List<ResignationApply> exists = resignationMapper.selectByUserId(userId);
        LocalDate now = LocalDate.now();
        for (ResignationApply r : exists) {
            if ("rejected".equalsIgnoreCase(r.getAuditStatus()) && r.getUpdateTime() != null) {
                LocalDate rejectDate = r.getUpdateTime().toLocalDate();
                Period diff = Period.between(rejectDate, now);
                if (diff.getDays() < RESUBMIT_COOLDOWN_DAYS) {
                    int remain = RESUBMIT_COOLDOWN_DAYS - diff.getDays();
                    throw new RuntimeException("离职申请被驳回后" + RESUBMIT_COOLDOWN_DAYS
                            + "天内不可重复提交，还需等待" + remain + "天");
                }
            }
        }
    }

    private void validateFields(ResignationApply apply) {
        if (apply.getTitle() == null || apply.getTitle().trim().isEmpty()) {
            throw new RuntimeException("请填写申请标题");
        }
        if (apply.getResignType() == null || apply.getResignType().trim().isEmpty()) {
            throw new RuntimeException("请选择离职类型");
        }
        String type = apply.getResignType().trim();
        if (type.contains("被动") || type.contains("辞退") || type.contains("开除")) {
            throw new RuntimeException("被动离职类型仅可由管理员发起，请与 HR 联系");
        }
        if (apply.getReason() == null || apply.getReason().trim().isEmpty()) {
            throw new RuntimeException("请填写离职原因");
        }
        if (apply.getExpectLeaveDate() == null) {
            throw new RuntimeException("请选择期望离职日期");
        }
        if (apply.getExpectLeaveDate().isBefore(LocalDate.now())) {
            throw new RuntimeException("期望离职日期不能早于今天");
        }
        if (apply.getHandoverPersonId() != null && apply.getHandoverPersonId().equals(apply.getUserId())) {
            throw new RuntimeException("工作交接人不能是您自己");
        }
        if (apply.getHandoverPersonId() != null) {
            SysUser handover = userMapper.selectById(apply.getHandoverPersonId().intValue());
            if (handover == null) {
                throw new RuntimeException("工作交接人不存在");
            }
            if (handover.getIsDeleted() != null && handover.getIsDeleted() == 1) {
                throw new RuntimeException("工作交接人已删除");
            }
            if (handover.getResignDate() != null && !handover.getResignDate().isAfter(LocalDate.now())) {
                throw new RuntimeException("工作交接人已离职，请选择在职员工");
            }
        }
    }

    private void validateAdvanceNotice(ResignationApply apply, SysUser user) {
        LocalDate today = LocalDate.now();
        LocalDate expectDate = apply.getExpectLeaveDate();
        int daysBetween = (int) (expectDate.toEpochDay() - today.toEpochDay());

        boolean isFormal = user.getFormalDate() != null && !user.getFormalDate().isAfter(today);
        int requiredDays = isFormal ? FORMAL_RESIGN_DAYS : PROBATION_RESIGN_DAYS;

        if (daysBetween < requiredDays) {
            String periodLabel = isFormal ? "正式员工" : "试用期员工";
            throw new RuntimeException(periodLabel + "离职需提前 " + requiredDays
                    + " 天申请，当前仅提前 " + daysBetween + " 天");
        }
    }

    private void validateNoOutstandingBusiness(Long userId) {
        StringBuilder sb = new StringBuilder();

        List<BusinessTripApply> trips = tripMapper.selectByUserId(userId);
        if (trips != null) {
            for (BusinessTripApply t : trips) {
                if ("PENDING".equalsIgnoreCase(t.getAuditStatus())) {
                    sb.append("存在待审批的出差申请（").append(t.getTitle()).append("）；");
                } else if ("approved".equalsIgnoreCase(t.getAuditStatus())) {
                    String reimburseStatus = t.getReimburseStatus();
                    if (reimburseStatus == null || !"已报销".equals(reimburseStatus)) {
                        sb.append("存在已通过但未报销的出差（").append(t.getTitle()).append("）；");
                    }
                }
            }
        }

        List<BusinessTripReimburse> reimburses = reimburseMapper.selectByUserId(userId);
        if (reimburses != null) {
            for (BusinessTripReimburse r : reimburses) {
                if ("PENDING".equalsIgnoreCase(r.getAuditStatus())) {
                    String label = "报销单#" + r.getId();
                    if (r.getTripApplyId() != null && trips != null) {
                        for (BusinessTripApply t : trips) {
                            if (r.getTripApplyId().equals(t.getId())) {
                                label = "报销申请[" + t.getTitle() + "]";
                                break;
                            }
                        }
                    }
                    sb.append("存在待审批的").append(label).append("；");
                }
            }
        }

        List<LeaveApply> leaves = leaveMapper.selectAll();
        if (leaves != null) {
            for (LeaveApply l : leaves) {
                if (userId.equals(l.getUserId() != null ? l.getUserId().longValue() : null)) {
                    if ("PENDING".equalsIgnoreCase(l.getAuditStatus())) {
                        sb.append("存在待审批的请假申请（").append(l.getTitle()).append("）；");
                    }
                }
            }
        }

        List<OvertimeApply> overtimes = overtimeMapper.selectByUserId(userId.intValue());
        if (overtimes != null) {
            for (OvertimeApply o : overtimes) {
                if ("PENDING".equalsIgnoreCase(o.getAuditStatus())) {
                    sb.append("存在待审批的加班申请（").append(o.getTitle()).append("）；");
                }
            }
        }

        if (sb.length() > 0) {
            throw new RuntimeException("离职前请先处理以下业务：" + sb.toString());
        }
    }

    private Long resolveAuditorId(ApprovalFlowNode node, Long applicantId) {
        if (node == null) return null;
        String type = node.getAuditorType();
        String ref = node.getAuditorRef();

        if ("SPEC".equalsIgnoreCase(type)) {
            if (ref == null || ref.trim().isEmpty()) return null;
            try {
                return Long.parseLong(ref.trim());
            } catch (NumberFormatException e) {
                return null;
            }
        }

        if ("ROLE".equalsIgnoreCase(type)) {
            if (ref == null || ref.trim().isEmpty()) return null;
            SysRole role = roleMapper.selectByRoleKey(ref.trim());
            if (role == null) return null;
            List<Long> userIds = userRoleMapper.selectUserIdsByRoleId(role.getId());
            return userIds != null && !userIds.isEmpty() ? userIds.get(0) : null;
        }

        if ("DEPT_LEADER".equalsIgnoreCase(type)) {
            if (applicantId == null) return null;
            SysUser applicant = userMapper.selectById(applicantId.intValue());
            if (applicant == null || applicant.getDeptId() == null) return null;
            SysDept dept = deptMapper.selectById(applicant.getDeptId());
            return dept != null ? dept.getLeaderId() : null;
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
}