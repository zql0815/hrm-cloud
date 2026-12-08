package com.hrm.client.controller;

import com.hrm.client.service.BusinessTripApplyService;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.BusinessTripApply;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/trip")
public class BusinessTripApplyController {
    private final BusinessTripApplyService businessTripApplyService;

    public BusinessTripApplyController(BusinessTripApplyService businessTripApplyService) {
        this.businessTripApplyService = businessTripApplyService;
    }

    private String validate(BusinessTripApply bta) {
        LocalDate today = LocalDate.now();
        LocalDateTime fixedStart = LocalDateTime.of(today, LocalTime.of(8, 0));
        LocalDateTime fixedEnd = LocalDateTime.of(today, LocalTime.of(20, 0));
        if (bta.getStartTime() == null || bta.getEndTime() == null) return "请填写出差起止时间";
        if (!bta.getStartTime().toLocalDate().equals(today)) return "出差申请仅限当天提交，过了凌晨12点便不可再提交";
        if (!bta.getStartTime().equals(fixedStart) || !bta.getEndTime().equals(fixedEnd)) return "出差时间固定为 08:00 - 20:00";
        return null;
    }

    @PostMapping("/apply")
    public ResponseResult<Void> apply(@RequestBody BusinessTripApply businessTripApply) {
        String err = validate(businessTripApply);
        if (err != null) return ResponseResult.failure(err);
        businessTripApplyService.add(businessTripApply);
        return ResponseResult.success(null);
    }

    @PutMapping("/reedit")
    public ResponseResult<Void> edit(@RequestBody BusinessTripApply businessTripApply) {
        String err = validate(businessTripApply);
        if (err != null) return ResponseResult.failure(err);
        businessTripApplyService.edit(businessTripApply);
        return ResponseResult.success(null);
    }

    @DeleteMapping("/{id}")
    public ResponseResult<Void> delete(@PathVariable Long id) {
        businessTripApplyService.deleteById(id);
        return ResponseResult.success(null);
    }

    @GetMapping("/{id}")
    public ResponseResult<BusinessTripApply> getById(@PathVariable Long id) {
        return ResponseResult.success(businessTripApplyService.getById(id));
    }

    @GetMapping("/mine")
    public ResponseResult<List<BusinessTripApply>> getMine(@RequestParam Long userId) {
        return ResponseResult.success(businessTripApplyService.getMine(userId));
    }

    @GetMapping("/all/list")
    public ResponseResult<Map<String, Object>> pageAll(@RequestParam(defaultValue = "1") int pageNum,
                                                       @RequestParam(defaultValue = "10") int pageSize) {
        List<BusinessTripApply> all = businessTripApplyService.getAll();
        int total = all.size();
        int from = Math.max(0, (pageNum - 1) * pageSize);
        int to = Math.min(total, from + pageSize);
        Map<String, Object> result = new HashMap<>();
        result.put("list", from >= total ? List.of() : all.subList(from, to));
        result.put("total", total);
        return ResponseResult.success(result);
    }
}