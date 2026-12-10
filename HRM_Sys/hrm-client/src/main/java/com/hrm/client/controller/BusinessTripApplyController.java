package com.hrm.client.controller;

import com.alibaba.excel.EasyExcel;
import com.hrm.client.service.BusinessTripApplyService;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.BusinessTripApply;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.*;

import java.io.OutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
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
        if (bta.getStartTime() == null || bta.getEndTime() == null) return "请填写出差起止时间";
        if (!bta.getEndTime().isAfter(bta.getStartTime())) return "结束时间必须晚于开始时间";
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

    @PostMapping("/{id}/archive")
    public ResponseResult<Void> archive(@PathVariable Long id) {
        businessTripApplyService.archive(id);
        return ResponseResult.success(null);
    }

    @PostMapping("/auto-archive")
    public ResponseResult<Void> autoArchive() {
        businessTripApplyService.autoArchiveEndedTrips();
        return ResponseResult.success(null);
    }

    @GetMapping("/reminder/pending")
    public ResponseResult<List<BusinessTripApply>> pendingReminder() {
        return ResponseResult.success(businessTripApplyService.getPendingTripsReminder());
    }

    @GetMapping("/reminder/upcoming")
    public ResponseResult<List<BusinessTripApply>> upcomingReminder() {
        return ResponseResult.success(businessTripApplyService.getUpcomingTripReminder());
    }

    @GetMapping("/export")
    public void export(HttpServletResponse response) throws Exception {
        List<BusinessTripApply> all = businessTripApplyService.getAll();
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        String fileName = URLEncoder.encode("出差申请明细_" + LocalDate.now(), StandardCharsets.UTF_8).replaceAll("\\+", "%20");
        response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + fileName + ".xlsx");
        try (OutputStream os = response.getOutputStream()) {
            List<List<Object>> rows = all.stream().map(t -> {
                List<Object> row = new java.util.ArrayList<>();
                row.add(t.getId());
                row.add(t.getUserId());
                row.add(t.getTitle());
                row.add(t.getDestination());
                row.add(t.getTransportType());
                row.add(t.getStartTime() != null ? t.getStartTime().toString() : "");
                row.add(t.getEndTime() != null ? t.getEndTime().toString() : "");
                row.add(t.getTotalDay());
                row.add(t.getHotelFee());
                row.add(t.getTransportFee());
                row.add(t.getTotalFee());
                row.add(t.getAuditStatus());
                row.add(t.getArchiveStatus() != null && t.getArchiveStatus() == 1 ? "已归档" : "未归档");
                row.add(t.getReimburseStatus());
                row.add(t.getReason());
                row.add(t.getCreateTime() != null ? t.getCreateTime().toString() : "");
                return row;
            }).toList();
            List<List<String>> head = List.of(
                    List.of("ID"), List.of("用户ID"), List.of("标题"), List.of("目的地"),
                    List.of("交通方式"), List.of("开始时间"), List.of("结束时间"), List.of("天数"),
                    List.of("住宿费"), List.of("交通费"), List.of("总费用"), List.of("审批状态"),
                    List.of("归档状态"), List.of("报销状态"), List.of("事由"), List.of("创建时间")
            );
            EasyExcel.write(os).head(head).sheet("出差申请").doWrite(rows);
        }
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