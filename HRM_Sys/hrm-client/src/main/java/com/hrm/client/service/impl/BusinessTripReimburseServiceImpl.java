package com.hrm.client.service.impl;

import com.hrm.client.service.BusinessTripReimburseService;
import com.hrm.common.config.GlobalConstant;
import com.hrm.common.entity.BusinessTripApply;
import com.hrm.common.entity.BusinessTripReimburse;
import com.hrm.common.entity.SysRole;
import com.hrm.common.mapper.BusinessTripApplyMapper;
import com.hrm.common.mapper.BusinessTripReimburseMapper;
import com.hrm.common.mapper.SysRoleMapper;
import com.hrm.common.mapper.SysUserRoleMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class BusinessTripReimburseServiceImpl implements BusinessTripReimburseService {

    private final BusinessTripReimburseMapper reimburseMapper;
    private final BusinessTripApplyMapper tripMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;

    public BusinessTripReimburseServiceImpl(BusinessTripReimburseMapper reimburseMapper,
                                            BusinessTripApplyMapper tripMapper,
                                            SysRoleMapper roleMapper,
                                            SysUserRoleMapper userRoleMapper) {
        this.reimburseMapper = reimburseMapper;
        this.tripMapper = tripMapper;
        this.roleMapper = roleMapper;
        this.userRoleMapper = userRoleMapper;
    }

    @Override
    @Transactional
    public void submit(BusinessTripReimburse reimburse) {
        BusinessTripApply trip = tripMapper.selectById(reimburse.getTripApplyId());
        if (trip == null) throw new RuntimeException("关联的出差申请不存在");
        if (!"approved".equalsIgnoreCase(trip.getAuditStatus())) {
            throw new RuntimeException("仅已审批通过的出差可以提交报销");
        }
        if (trip.getEndTime() == null || trip.getEndTime().isAfter(LocalDateTime.now())) {
            throw new RuntimeException("出差行程结束后才能提交报销");
        }
        BusinessTripReimburse existing = reimburseMapper.selectByTripApplyId(reimburse.getTripApplyId());
        if (existing != null) {
            if ("REJECTED".equalsIgnoreCase(existing.getAuditStatus())) {
                reimburseMapper.deleteById(existing.getId());
            } else {
                throw new RuntimeException("该出差已存在报销申请");
            }
        }
        if (reimburse.getInvoiceUrls() == null || reimburse.getInvoiceUrls().trim().isEmpty()) {
            throw new RuntimeException("请至少上传一张发票");
        }
        reimburse.setUserId(trip.getUserId());
        fillActualTotal(reimburse);
        reimburse.setAuditStatus("PENDING");
        reimburse.setAuditLevel(1);
        reimburse.setCurrentAuditorId(findFirstAuditor());
        reimburseMapper.insert(reimburse);

        BusinessTripApply update = new BusinessTripApply();
        update.setId(trip.getId());
        update.setReimburseStatus("审批中");
        tripMapper.update(update);
    }

    @Override
    public void edit(BusinessTripReimburse reimburse) {
        BusinessTripReimburse before = reimburseMapper.selectById(reimburse.getId());
        if (before == null) throw new RuntimeException("报销申请不存在");
        if (!"PENDING".equalsIgnoreCase(before.getAuditStatus())) {
            throw new RuntimeException("仅待审批状态可编辑");
        }
        reimburse.setUserId(before.getUserId());
        reimburse.setAuditStatus(before.getAuditStatus());
        reimburse.setAuditLevel(before.getAuditLevel());
        reimburse.setCurrentAuditorId(before.getCurrentAuditorId());
        fillActualTotal(reimburse);
        reimburseMapper.update(reimburse);
    }

    @Override
    public BusinessTripReimburse getById(Long id) {
        return reimburseMapper.selectById(id);
    }

    @Override
    public List<BusinessTripReimburse> getAll() {
        return reimburseMapper.selectAll();
    }

    @Override
    public List<BusinessTripReimburse> getMine(Long userId) {
        return reimburseMapper.selectByUserId(userId);
    }

    @Override
    public void deleteById(Long id) {
        BusinessTripReimburse before = reimburseMapper.selectById(id);
        if (before == null) throw new RuntimeException("报销申请不存在");
        if (!"PENDING".equalsIgnoreCase(before.getAuditStatus())) {
            throw new RuntimeException("仅待审批状态可撤销");
        }
        reimburseMapper.deleteById(id);

        if (before.getTripApplyId() != null) {
            BusinessTripApply update = new BusinessTripApply();
            update.setId(before.getTripApplyId());
            update.setReimburseStatus("未提交");
            tripMapper.update(update);
        }
    }

    @Override
    @Transactional
    public void approve(Long id, Long auditorId, boolean forward, String remark) {
        BusinessTripReimburse r = reimburseMapper.selectById(id);
        if (r == null) throw new RuntimeException("报销申请不存在");
        if (!"PENDING".equalsIgnoreCase(r.getAuditStatus())) {
            throw new RuntimeException("仅待审批状态可以审批");
        }

        SysRole adminRole = roleMapper.selectByRoleKey(GlobalConstant.ROLE_KEY_ADMIN);
        boolean isAdmin = adminRole != null
                && userRoleMapper.selectUserIdsByRoleId(adminRole.getId()).contains(auditorId);

        BusinessTripReimburse update = new BusinessTripReimburse();
        update.setId(id);
        update.setAuditRemark(remark);

        if (isAdmin || !forward) {
            update.setAuditStatus("approved");
            update.setCurrentAuditorId(null);
            update.setAuditLevel(null);
        } else {
            Integer level = r.getAuditLevel() != null ? r.getAuditLevel() : 1;
            if (level == 1) {
                Long next = findRoleUser(GlobalConstant.ROLE_KEY_HR);
                if (next != null) {
                    update.setAuditLevel(2);
                    update.setCurrentAuditorId(next);
                } else {
                    update.setAuditStatus("approved");
                    update.setCurrentAuditorId(null);
                }
            } else {
                Long next = findRoleUser(GlobalConstant.ROLE_KEY_ADMIN);
                if (next != null) {
                    update.setAuditLevel(level + 1);
                    update.setCurrentAuditorId(next);
                } else {
                    update.setAuditStatus("approved");
                    update.setCurrentAuditorId(null);
                }
            }
        }
        reimburseMapper.update(update);

        if ("approved".equalsIgnoreCase(update.getAuditStatus())) {
            BusinessTripApply tUpdate = new BusinessTripApply();
            tUpdate.setId(r.getTripApplyId());
            tUpdate.setReimburseStatus("已报销");
            tripMapper.update(tUpdate);
        }
    }

    @Override
    @Transactional
    public void reject(Long id, String remark) {
        BusinessTripReimburse r = reimburseMapper.selectById(id);
        if (r == null) throw new RuntimeException("报销申请不存在");
        if (!"PENDING".equalsIgnoreCase(r.getAuditStatus())) {
            throw new RuntimeException("仅待审批状态可以驳回");
        }
        if (remark == null || remark.isBlank()) throw new RuntimeException("驳回必须填写理由");

        BusinessTripReimburse update = new BusinessTripReimburse();
        update.setId(id);
        update.setAuditStatus("REJECTED");
        update.setAuditRemark(remark);
        update.setCurrentAuditorId(null);
        update.setAuditLevel(null);
        reimburseMapper.update(update);

        if (r.getTripApplyId() != null) {
            BusinessTripApply tUpdate = new BusinessTripApply();
            tUpdate.setId(r.getTripApplyId());
            tUpdate.setReimburseStatus("已驳回");
            tripMapper.update(tUpdate);
        }
    }

    private void fillActualTotal(BusinessTripReimburse r) {
        BigDecimal sum = BigDecimal.ZERO;
        if (r.getActualHotelFee() != null) sum = sum.add(r.getActualHotelFee());
        if (r.getActualTransportFee() != null) sum = sum.add(r.getActualTransportFee());
        if (r.getActualMealFee() != null) sum = sum.add(r.getActualMealFee());
        if (r.getActualOtherFee() != null) sum = sum.add(r.getActualOtherFee());
        r.setActualTotalFee(sum);
    }

    private Long findFirstAuditor() {
        Long hr = findRoleUser(GlobalConstant.ROLE_KEY_HR);
        if (hr != null) return hr;
        return findRoleUser(GlobalConstant.ROLE_KEY_ADMIN);
    }

    private Long findRoleUser(String roleKey) {
        SysRole role = roleMapper.selectByRoleKey(roleKey);
        if (role != null && role.getId() != null) {
            List<Long> userIds = userRoleMapper.selectUserIdsByRoleId(role.getId());
            if (userIds != null && !userIds.isEmpty()) {
                return userIds.get(0);
            }
        }
        return null;
    }
}