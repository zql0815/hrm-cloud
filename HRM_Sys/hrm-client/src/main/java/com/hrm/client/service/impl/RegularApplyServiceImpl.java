package com.hrm.client.service.impl;

import com.hrm.client.service.RegularApplyService;
import com.hrm.common.config.GlobalConstant;
import com.hrm.common.entity.*;
import com.hrm.common.mapper.*;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class RegularApplyServiceImpl implements RegularApplyService {

    private static final String TEMPLATE_KEY = "REGULAR";

    private final RegularApplyMapper regularMapper;
    private final ApprovalFlowNodeMapper nodeMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysUserMapper userMapper;
    private final SysDeptMapper deptMapper;

    public RegularApplyServiceImpl(RegularApplyMapper regularMapper,
                                   ApprovalFlowNodeMapper nodeMapper,
                                   SysRoleMapper roleMapper,
                                   SysUserRoleMapper userRoleMapper,
                                   SysUserMapper userMapper,
                                   SysDeptMapper deptMapper) {
        this.regularMapper = regularMapper;
        this.nodeMapper = nodeMapper;
        this.roleMapper = roleMapper;
        this.userRoleMapper = userRoleMapper;
        this.userMapper = userMapper;
        this.deptMapper = deptMapper;
    }

    @Override
    public void add(RegularApply regularApply) {
        SysUser user = validateUserActive(regularApply.getUserId());
        validateProbation(user);
        validateNoPendingApply(regularApply.getUserId());
        validateFields(regularApply, user);

        if (regularApply.getTitle() == null || regularApply.getTitle().trim().isEmpty()) {
            regularApply.setTitle("转正申请-" + (user.getRealName() != null ? user.getRealName() : ""));
        }

        regularApply.setAuditStatus("PENDING");
        regularApply.setAuditLevel(1);
        regularApply.setCreateTime(LocalDateTime.now());

        ApprovalFlowNode firstNode = nodeMapper.selectFirstByTemplateKey(TEMPLATE_KEY);
        if (firstNode != null) {
            regularApply.setTemplateId(firstNode.getTemplateId());
            regularApply.setCurrentNodeId(firstNode.getId());
            Long auditorId = resolveAuditorId(firstNode, regularApply.getUserId());
            regularApply.setCurrentAuditorId(auditorId);
        } else {
            regularApply.setCurrentAuditorId(findFallbackAuditorId());
        }

        regularMapper.insert(regularApply);
    }

    @Override
    public void edit(RegularApply regularApply) {
        RegularApply before = regularMapper.selectById(regularApply.getId());
        if (before == null) {
            throw new RuntimeException("转正申请不存在");
        }
        if (!"PENDING".equalsIgnoreCase(before.getAuditStatus())) {
            throw new RuntimeException("仅待审批状态可编辑");
        }
        SysUser user = validateUserActive(before.getUserId());
        validateProbation(user);

        regularApply.setUserId(before.getUserId());
        regularApply.setAuditStatus(before.getAuditStatus());
        regularApply.setAuditLevel(before.getAuditLevel());
        regularApply.setCurrentNodeId(before.getCurrentNodeId());
        regularApply.setCurrentAuditorId(before.getCurrentAuditorId());
        regularApply.setTemplateId(before.getTemplateId());

        validateFields(regularApply, user);
        regularMapper.update(regularApply);
    }

    @Override
    public RegularApply getById(Long id) {
        return regularMapper.selectById(id);
    }

    @Override
    public List<RegularApply> getMine(Long userId) {
        return regularMapper.selectByUserId(userId);
    }

    @Override
    public List<RegularApply> getAll() {
        return regularMapper.selectAll();
    }

    @Override
    public void cancel(Long id) {
        RegularApply before = regularMapper.selectById(id);
        if (before == null) {
            throw new RuntimeException("转正申请不存在");
        }
        if (!"PENDING".equalsIgnoreCase(before.getAuditStatus())) {
            throw new RuntimeException("仅待审批状态可撤回");
        }
        regularMapper.deleteById(id);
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
            throw new RuntimeException("账号已停用，无法提交转正申请");
        }
        if (user.getResignDate() != null && !user.getResignDate().isAfter(LocalDate.now())) {
            throw new RuntimeException("员工已离职，无法提交转正申请");
        }
        return user;
    }

    private void validateProbation(SysUser user) {
        LocalDate today = LocalDate.now();
        boolean alreadyFormal = user.getFormalDate() != null && !user.getFormalDate().isAfter(today);
        if (alreadyFormal) {
            throw new RuntimeException("您已是正式员工，无需申请转正");
        }
    }

    private void validateNoPendingApply(Long userId) {
        if (userId == null) return;
        List<RegularApply> exists = regularMapper.selectByUserId(userId);
        for (RegularApply r : exists) {
            if ("PENDING".equalsIgnoreCase(r.getAuditStatus())) {
                throw new RuntimeException("您已存在待审批的转正申请，不可重复提交");
            }
            if ("approved".equalsIgnoreCase(r.getAuditStatus())) {
                throw new RuntimeException("您已有审批通过的转正申请，无需再次申请");
            }
        }
    }

    private void validateFields(RegularApply apply, SysUser user) {
        if (apply.getExpectDate() == null) {
            throw new RuntimeException("请选择拟转正日期");
        }
        if (apply.getExpectDate().isBefore(LocalDate.now())) {
            throw new RuntimeException("拟转正日期不能早于今天");
        }
        if (user.getHireDate() != null && apply.getExpectDate().isBefore(user.getHireDate())) {
            throw new RuntimeException("拟转正日期不能早于入职日期");
        }
        if (apply.getSelfReview() != null && apply.getSelfReview().trim().length() > 500) {
            throw new RuntimeException("试用期说明不能超过 500 字");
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
