package com.hrm.admin.controller;

import com.hrm.admin.util.AdminDataScope;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.BusinessTripApply;
import com.hrm.common.mapper.BusinessTripApplyMapper;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/admin/trip")
public class AdminBusinessTripApplyController {

    private final BusinessTripApplyMapper mapper;
    private final AdminDataScope scope;

    public AdminBusinessTripApplyController(BusinessTripApplyMapper mapper, AdminDataScope scope) {
        this.mapper = mapper;
        this.scope = scope;
    }

    @GetMapping("/list")
    public ResponseResult<List<BusinessTripApply>> list(@RequestHeader(value = "token", required = false) String token) {
        List<BusinessTripApply> all = mapper.selectAll();
        return ResponseResult.success(scope.filterApprovalList(token, all,
                t -> t.getUserId(),
                t -> t.getCurrentAuditorId(),
                t -> t.getAuditStatus()));
    }

    @GetMapping("/{id}")
    public ResponseResult<BusinessTripApply> getById(@PathVariable Long id) {
        return ResponseResult.success(mapper.selectById(id));
    }
}