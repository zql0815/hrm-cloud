package com.hrm.client.service.impl;

import com.hrm.client.service.ApprovalFlowService;
import com.hrm.common.entity.*;
import com.hrm.common.mapper.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ApprovalFlowServiceImpl implements ApprovalFlowService {

    @Autowired
    private ApprovalFlowTemplateMapper templateMapper;
    @Autowired
    private ApprovalFlowNodeMapper nodeMapper;
    @Autowired
    private ApprovalFlowRecordMapper recordMapper;
    @Autowired
    private SysRoleMapper roleMapper;
    @Autowired
    private SysUserRoleMapper userRoleMapper;
    @Autowired
    private SysUserMapper userMapper;
    @Autowired
    private SysDeptMapper deptMapper;

    @Override
    public ApprovalFlowTemplate getTemplate(String templateKey) {
        return templateMapper.selectByKey(templateKey);
    }

    @Override
    public ApprovalFlowNode getFirstNode(String templateKey) {
        return nodeMapper.selectFirstByTemplateKey(templateKey);
    }

    @Override
    public ApprovalFlowNode getNextNode(Long templateId, Integer currentSort) {
        return nodeMapper.selectByTemplateAndSort(templateId, currentSort + 1);
    }

    @Override
    public Long resolveAuditorId(ApprovalFlowNode node, Long applicantId) {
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

    @Override
    public void insertRecord(ApprovalFlowRecord record) {
        recordMapper.insert(record);
    }
}