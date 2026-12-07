package com.hrm.client.controller;

import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.ApprovalFlowRecord;
import com.hrm.common.entity.BusinessTripApply;
import com.hrm.common.entity.OvertimeApply;
import com.hrm.common.mapper.ApprovalFlowRecordMapper;
import com.hrm.common.mapper.BusinessTripApplyMapper;
import com.hrm.common.mapper.OvertimeApplyMapper;
import com.hrm.common.utils.JwtTemplate;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 员工端审批流只读接口。
 * 只能查自己的申请；审批人角色（admin / hr / leader）可查看全部。
 */
@RestController
@RequestMapping("/approval")
public class ApprovalFlowController {

    private final ApprovalFlowRecordMapper recordMapper;
    private final OvertimeApplyMapper overtimeApplyMapper;
    private final BusinessTripApplyMapper tripApplyMapper;
    private final JwtTemplate jwtTemplate;

    public ApprovalFlowController(ApprovalFlowRecordMapper recordMapper,
                                  OvertimeApplyMapper overtimeApplyMapper,
                                  BusinessTripApplyMapper tripApplyMapper,
                                  JwtTemplate jwtTemplate) {
        this.recordMapper = recordMapper;
        this.overtimeApplyMapper = overtimeApplyMapper;
        this.tripApplyMapper = tripApplyMapper;
        this.jwtTemplate = jwtTemplate;
    }

    @GetMapping("/records")
    public ResponseResult<List<ApprovalFlowRecord>> records(@RequestParam("applyType") String applyType,
                                                            @RequestParam("applyId") Long applyId,
                                                            HttpServletRequest request) {
        String type = applyType == null ? "" : applyType.trim().toUpperCase();
        Long ownerId = ownerOf(type, applyId);
        if (ownerId == null) {
            return ResponseResult.failure("404", "申请单不存在");
        }

        Map<String, Object> payload = jwtTemplate.parseToken(request.getHeader("token"));
        Long currentUserId = toLong(payload.get("userId"));
        String roleKey = payload.get("roleKey") == null ? "" : String.valueOf(payload.get("roleKey")).toLowerCase();

        boolean isManager = roleKey.contains("admin") || roleKey.contains("hr") || roleKey.contains("leader");
        if (!isManager && (currentUserId == null || !currentUserId.equals(ownerId))) {
            return ResponseResult.failure("403", "只能查看自己的审批进度");
        }

        return ResponseResult.success(recordMapper.selectByApply(type, applyId));
    }

    private Long ownerOf(String type, Long applyId) {
        if ("OVERTIME".equals(type)) {
            OvertimeApply apply = overtimeApplyMapper.selectById(applyId.intValue());
            return apply == null || apply.getUserId() == null ? null : apply.getUserId().longValue();
        }
        if ("TRIP".equals(type)) {
            BusinessTripApply apply = tripApplyMapper.selectById(applyId);
            return apply == null ? null : apply.getUserId();
        }
        return null;
    }

    private Long toLong(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return Long.valueOf(String.valueOf(value));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
