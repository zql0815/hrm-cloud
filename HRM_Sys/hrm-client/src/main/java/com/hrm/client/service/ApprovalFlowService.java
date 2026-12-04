package com.hrm.client.service;

import com.hrm.common.entity.ApprovalFlowNode;
import com.hrm.common.entity.ApprovalFlowRecord;
import com.hrm.common.entity.ApprovalFlowTemplate;

public interface ApprovalFlowService {

    ApprovalFlowTemplate getTemplate(String templateKey);

    ApprovalFlowNode getFirstNode(String templateKey);

    ApprovalFlowNode getNextNode(Long templateId, Integer currentSort);

    Long resolveAuditorId(ApprovalFlowNode node, Long applicantId);

    void insertRecord(ApprovalFlowRecord record);
}