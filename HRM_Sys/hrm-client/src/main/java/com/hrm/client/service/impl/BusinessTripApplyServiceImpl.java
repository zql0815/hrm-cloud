package com.hrm.client.service.impl;

import com.hrm.client.service.AttendanceService;
import com.hrm.client.service.BusinessTripApplyService;
import com.hrm.common.config.GlobalConstant;
import com.hrm.common.entity.ApprovalFlowNode;
import com.hrm.common.entity.BusinessTripApply;
import com.hrm.common.entity.SysRole;
import com.hrm.common.mapper.ApprovalFlowNodeMapper;
import com.hrm.common.mapper.BusinessTripApplyMapper;
import com.hrm.common.mapper.SysRoleMapper;
import com.hrm.common.mapper.SysUserRoleMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class BusinessTripApplyServiceImpl implements BusinessTripApplyService {

    private static final String TEMPLATE_KEY = "TRIP";

    private final BusinessTripApplyMapper mapper;
    private final AttendanceService attendanceService;
    private final ApprovalFlowNodeMapper nodeMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;

    public BusinessTripApplyServiceImpl(BusinessTripApplyMapper mapper,
                                       AttendanceService attendanceService,
                                       ApprovalFlowNodeMapper nodeMapper,
                                       SysRoleMapper roleMapper,
                                       SysUserRoleMapper userRoleMapper) {
        this.mapper = mapper;
        this.attendanceService = attendanceService;
        this.nodeMapper = nodeMapper;
        this.roleMapper = roleMapper;
        this.userRoleMapper = userRoleMapper;
    }

    @Override
    @Transactional
    public void add(BusinessTripApply apply) {
        validateTrip(apply);
        apply.setAuditStatus("PENDING");
        apply.setAuditLevel(1);

        ApprovalFlowNode firstNode = nodeMapper.selectFirstByTemplateKey(TEMPLATE_KEY);
        if (firstNode != null) {
            apply.setTemplateId(firstNode.getTemplateId());
            apply.setCurrentNodeId(firstNode.getId());
            Long auditorId = resolveAuditorId(firstNode);
            apply.setCurrentAuditorId(auditorId);
        } else {
            apply.setCurrentAuditorId(findFallbackAuditorId());
        }

        fillDerivedFields(apply);
        mapper.insert(apply);
    }

    private void fillDerivedFields(BusinessTripApply apply) {
        if (apply.getTotalDay() == null
                && apply.getStartTime() != null
                && apply.getEndTime() != null) {
            long days = java.time.temporal.ChronoUnit.DAYS.between(
                    apply.getStartTime().toLocalDate(),
                    apply.getEndTime().toLocalDate()) + 1;
            apply.setTotalDay(BigDecimal.valueOf(days));
        }

        if (apply.getHotelFee() != null || apply.getTransportFee() != null) {
            apply.setTotalFee(
                    (apply.getHotelFee() != null ? apply.getHotelFee() : BigDecimal.ZERO)
                            .add(apply.getTransportFee() != null ? apply.getTransportFee() : BigDecimal.ZERO)
            );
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

    @Override
    public void edit(BusinessTripApply apply) {
        BusinessTripApply before = mapper.selectById(apply.getId());
        if (before == null) {
            throw new RuntimeException("出差申请不存在");
        }
        if (!"PENDING".equalsIgnoreCase(before.getAuditStatus())) {
            throw new RuntimeException("仅待审批状态可编辑");
        }
        apply.setUserId(before.getUserId());
        apply.setAuditStatus(before.getAuditStatus());
        apply.setAuditLevel(before.getAuditLevel());
        apply.setCurrentNodeId(before.getCurrentNodeId());
        apply.setCurrentAuditorId(before.getCurrentAuditorId());
        validateTrip(apply);
        fillDerivedFields(apply);
        mapper.update(apply);
        triggerRecalcIfStatusChanged(before, apply);
    }

    @Override
    public BusinessTripApply getById(Long id) {
        return mapper.selectById(id);
    }

    @Override
    public List<BusinessTripApply> getAll() {
        return mapper.selectAll();
    }

    @Override
    public void deleteById(Long id) {
        BusinessTripApply before = mapper.selectById(id);
        if (before == null) {
            throw new RuntimeException("出差申请不存在");
        }
        if (!"PENDING".equalsIgnoreCase(before.getAuditStatus())) {
            throw new RuntimeException("仅待审批状态可撤销");
        }
        mapper.deleteById(id);
    }

    @Override
    public List<BusinessTripApply> getMine(Long userId) {
        return mapper.selectByUserId(userId);
    }

    private void triggerRecalcIfStatusChanged(BusinessTripApply before, BusinessTripApply after) {
        if (before == null || after == null) return;
        String oldStatus = before.getAuditStatus();
        String newStatus = after.getAuditStatus();
        Long uid = after.getUserId();
        if ("approved".equalsIgnoreCase(newStatus) && !"approved".equalsIgnoreCase(oldStatus)) {
            recalcRange(uid, after.getStartTime(), after.getEndTime());
        } else if (!"approved".equalsIgnoreCase(newStatus) && "approved".equalsIgnoreCase(oldStatus)) {
            recalcRange(uid, before.getStartTime(), before.getEndTime());
        }
    }

    private void recalcRange(Long userId, LocalDateTime start, LocalDateTime end) {
        if (userId == null || start == null || end == null) return;
        LocalDate d1 = start.toLocalDate();
        LocalDate d2 = end.toLocalDate();
        for (LocalDate d = d1; !d.isAfter(d2); d = d.plusDays(1)) {
            try {
                attendanceService.recalcForUserAndDate(userId, d);
            } catch (Exception ignored) {
            }
        }
    }

    private void validateTrip(BusinessTripApply apply) {
        if (apply.getUserId() == null) return;
        if (apply.getStartTime() == null) throw new RuntimeException("请选择出差开始时间");
        if (apply.getEndTime() == null) throw new RuntimeException("请选择出差结束时间");
        if (apply.getEndTime().isBefore(apply.getStartTime())) {
            throw new RuntimeException("结束时间不能早于开始时间");
        }
    }
}