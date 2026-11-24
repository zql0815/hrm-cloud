package com.hrm.backend.controller;

import com.github.pagehelper.PageInfo;
import com.hrm.backend.dto.ResponseResult;
import com.hrm.backend.entity.BusinessTripApply;
import com.hrm.backend.service.BusinessTripApplyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequestMapping("/api/trip")
public class BusinessTripApplyController {
    @Autowired
    private BusinessTripApplyService businessTripApplyService;

    @GetMapping("/all/list")
    public ResponseResult page(@RequestParam("pageNum") int pageNum,
                               @RequestParam("pageSize") int pageSize) {
        PageInfo<BusinessTripApply> pageInfo = businessTripApplyService.page(pageNum, pageSize);
        return ResponseResult.success(pageInfo);
    }
}
