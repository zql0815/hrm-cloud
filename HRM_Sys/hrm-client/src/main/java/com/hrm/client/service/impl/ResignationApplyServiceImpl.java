package com.hrm.client.service.impl;

import com.hrm.client.service.ResignationApplyService;
import com.hrm.common.config.GlobalConstant;
import com.hrm.common.entity.ApprovalFlowNode;
import com.hrm.common.entity.ResignationApply;
import com.hrm.common.entity.SysRole;
import com.hrm.common.entity.SysUser;
import com.hrm.common.mapper.ApprovalFlowNodeMapper;
import com.hrm.common.mapper.ResignationApplyMapper;
import com.hrm.common.mapper.SysRoleMapper;
import com.hrm.common.mapper.SysUserMapper;
import com.hrm.common.mapper.SysUserRoleMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class ResignationApplyServiceImpl implements ResignationApplyService {

    private static final String TEMPLATE_KEY = "RESIGNATION";

    private final ResignationApplyMapper resignationMapper;
    private final ApprovalFlowNodeMapper nodeMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysUserMapper userMapper;

    public ResignationApplyServiceImpl(ResignationApplyMapper resignationMapper,
                                       ApprovalFlowNodeMapper nodeMapper,
                                       SysRoleMapper roleMapper,
                                       SysUserRoleMapper userRoleMapper,
                                       SysUserMapper userMapper) {
        this.resignationMapper = resignationMapper;
        this.nodeMapper = nodeMapper;
        this.roleMapper = roleMapper;
        this.userRoleMapper = userRoleMapper;
        this.userMapper = userMapper;
    }

    @Override
    public void add(ResignationApply resignationApply) {
        validateNoPendingApply(resignationApply.getUserId());
        validateFields(resignationApply);

        resignationApply.setAuditStatus("PENDING");
        resignationApply.setAuditLevel(1);
        resignationApply.setCreateTime(LocalDateTime.now());

        ApprovalFlowNode firstNode = nodeMapper.selectFirstByTemplateKey(TEMPLATE_KEY);
        if (firstNode != null) {
            resignationApply.setTemplateId(firstNode.getTemplateId());
            resignationApply.setCurrentNodeId(firstNode.getId());
            Long auditorId = resolveAuditorId(firstNode);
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
        resignationApply.setUserId(before.getUserId());
        resignationApply.setAuditStatus(before.getAuditStatus());
        resignationApply.setAuditLevel(before.getAuditLevel());
        resignationApply.setCurrentNodeId(before.getCurrentNodeId());
        resignationApply.setCurrentAuditorId(before.getCurrentAuditorId());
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

    private void validateFields(ResignationApply apply) {
        if (apply.getUserId() == null) {
            throw new RuntimeException("申请人不能为空");
        }
        if (apply.getTitle() == null || apply.getTitle().trim().isEmpty()) {
            throw new RuntimeException("请填写申请标题");
        }
        if (apply.getResignType() == null || apply.getResignType().trim().isEmpty()) {
            throw new RuntimeException("请选择离职类型");
        }
        if (apply.getExpectLeaveDate() == null) {
            throw new RuntimeException("请选择期望离职日期");
        }
        if (apply.getApplyDate() != null && apply.getExpectLeaveDate().isBefore(apply.getApplyDate())) {
            throw new RuntimeException("期望离职日期不能早于申请日期");
        }
        if (apply.getExpectLeaveDate().isBefore(LocalDate.now())) {
            throw new RuntimeException("期望离职日期不能早于今天");
        }
        if (apply.getHandoverPersonId() != null && apply.getHandoverPersonId().equals(apply.getUserId())) {
            throw new RuntimeException("工作交接人不能是您自己");
        }
        if (apply.getHandoverPersonId() != null) {
            SysUser handover = userMapper.selectById(apply.getHandoverPersonId().intValue());
            if (handover == null || (handover.getIsDeleted() != null && handover.getIsDeleted() == 1)) {
                throw new RuntimeException("工作交接人不存在或已离职");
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
}