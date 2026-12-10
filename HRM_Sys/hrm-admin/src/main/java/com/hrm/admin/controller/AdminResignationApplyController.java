package com.hrm.admin.controller;

import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.ResignationApply;
import com.hrm.common.entity.SysUser;
import com.hrm.common.mapper.ResignationApplyMapper;
import com.hrm.common.mapper.SysUserMapper;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin/resignation")
public class AdminResignationApplyController {

    private final ResignationApplyMapper mapper;
    private final SysUserMapper userMapper;

    public AdminResignationApplyController(ResignationApplyMapper mapper, SysUserMapper userMapper) {
        this.mapper = mapper;
        this.userMapper = userMapper;
    }

    @GetMapping("/list")
    public ResponseResult<List<ResignationApply>> list(
            @RequestParam(required = false) String auditStatus,
            @RequestParam(required = false) String resignType,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) Long deptId,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        List<ResignationApply> list = mapper.selectList(auditStatus, resignType, userId, deptId, startDate, endDate);
        return ResponseResult.success(list);
    }

    @GetMapping("/{id}")
    public ResponseResult<ResignationApply> getById(@PathVariable Long id) {
        return ResponseResult.success(mapper.selectById(id));
    }

    @GetMapping("/stats")
    public ResponseResult<Map<String, Object>> stats() {
        return ResponseResult.success(mapper.selectStats());
    }

    @PostMapping("/force")
    public ResponseResult<Void> forceResign(@RequestBody Map<String, Object> params) {
        Long userId = Long.valueOf(params.get("userId").toString());
        String resignType = (String) params.getOrDefault("resignType", "被动离职");
        String reason = (String) params.getOrDefault("reason", "");
        LocalDate expectLeaveDate = params.get("expectLeaveDate") != null
                ? LocalDate.parse(params.get("expectLeaveDate").toString())
                : LocalDate.now();

        SysUser user = userMapper.selectById(userId.intValue());
        if (user == null) {
            return ResponseResult.failure("400", "员工不存在");
        }
        if (user.getResignDate() != null && !user.getResignDate().isAfter(LocalDate.now())) {
            return ResponseResult.failure("400", "员工已离职");
        }

        List<ResignationApply> exists = mapper.selectByUserId(userId);
        for (ResignationApply r : exists) {
            if ("PENDING".equalsIgnoreCase(r.getAuditStatus())) {
                return ResponseResult.failure("400", "该员工已存在待审批的离职申请");
            }
            if ("approved".equalsIgnoreCase(r.getAuditStatus())) {
                return ResponseResult.failure("400", "该员工已有审批通过的离职申请");
            }
        }

        ResignationApply apply = new ResignationApply();
        apply.setUserId(userId);
        apply.setTitle("[" + resignType + "] " + user.getRealName() + " 离职申请");
        apply.setResignType(resignType);
        apply.setApplyDate(LocalDate.now());
        apply.setExpectLeaveDate(expectLeaveDate);
        apply.setReason(reason);
        apply.setAuditStatus("PENDING");
        apply.setAuditLevel(1);
        apply.setCreateTime(LocalDateTime.now());
        mapper.insert(apply);

        return ResponseResult.success(null);
    }

    @DeleteMapping("/{id}")
    public ResponseResult<Void> delete(@PathVariable Long id) {
        ResignationApply before = mapper.selectById(id);
        if (before == null) {
            return ResponseResult.failure("400", "离职申请不存在");
        }
        mapper.deleteById(id);
        return ResponseResult.success(null);
    }
}