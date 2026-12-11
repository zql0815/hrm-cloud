package com.hrm.client.controller;

import com.hrm.client.service.LeaveApplyService;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.LeaveApply;
import lombok.SneakyThrows;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Base64;
import java.util.List;

@RestController
@RequestMapping("/leaveApply")
public class LeaveApplyController {
    private final LeaveApplyService leaveApplyService;

    public LeaveApplyController(LeaveApplyService leaveApplyService) {
        this.leaveApplyService = leaveApplyService;
    }

    @PostMapping("/apply")
    public ResponseResult<Void> apply(@RequestBody LeaveApply leaveApply) {
        try {
            leaveApplyService.add(leaveApply);
        } catch (RuntimeException e) {
            return ResponseResult.failure(e.getMessage());
        }
        return ResponseResult.success(null);
    }

    @PutMapping("/reedit")
    public ResponseResult<Void> edit(@RequestBody LeaveApply leaveApply) {
        try {
            leaveApplyService.edit(leaveApply);
        } catch (RuntimeException e) {
            return ResponseResult.failure(e.getMessage());
        }
        return ResponseResult.success(null);
    }

    @GetMapping("/{id}")
    public ResponseResult<LeaveApply> getById(@PathVariable("id") Integer id) {
        return ResponseResult.success(leaveApplyService.getById(id));
    }

    @GetMapping("/mine")
    public ResponseResult<List<LeaveApply>> getMine(@RequestParam("userId") Integer userId) {
        return ResponseResult.success(leaveApplyService.getMine(userId));
    }

    @GetMapping("/all")
    public ResponseResult<List<LeaveApply>> getAll() {
        return ResponseResult.success(leaveApplyService.getAll());
    }

    @PutMapping("/audit")
    public ResponseResult<Void> audit(@RequestParam("id") Integer id,
                                      @RequestParam("status") String status,
                                      @RequestParam(value = "rejectReason", required = false) String rejectReason,
                                      @RequestParam(value = "auditorId", required = false) Integer auditorId) {
        try {
            leaveApplyService.updateAuditStatus(id, status, rejectReason, auditorId);
        } catch (RuntimeException e) {
            return ResponseResult.failure(e.getMessage());
        }
        return ResponseResult.success(null);
    }

    @PostMapping("/cancel/{id}")
    public ResponseResult<Void> cancel(@PathVariable("id") Integer id) {
        try {
            leaveApplyService.cancel(id);
        } catch (RuntimeException e) {
            return ResponseResult.failure(e.getMessage());
        }
        return ResponseResult.success(null);
    }

    /**
     * 上传医院诊断证明（与头像一致：multipart 收文件 → 转 dataURL 入库）。
     */
    @PostMapping("/cert")
    @SneakyThrows
    public ResponseResult<String> uploadCert(@RequestParam("id") Integer id,
                                             @RequestPart("file") MultipartFile file) {
        String contentType = file.getContentType();
        String fname = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase();
        boolean byMime = contentType != null && contentType.startsWith("image/");
        boolean byExt = fname.endsWith(".png") || fname.endsWith(".jpg") || fname.endsWith(".jpeg")
                || fname.endsWith(".gif") || fname.endsWith(".bmp") || fname.endsWith(".webp");
        if (!byMime && !byExt) {
            return ResponseResult.failure("请上传图片文件（JPG / PNG）");
        }
        if (file.getSize() > 5 * 1024 * 1024) {
            return ResponseResult.failure("图片不能超过 5MB");
        }
        if (contentType == null || !contentType.startsWith("image/")) {
            contentType = byExt ? guessMime(fname) : "image/png";
        }
        byte[] bytes = file.getBytes();
        String dataUrl = "data:" + contentType + ";base64," + Base64.getEncoder().encodeToString(bytes);
        try {
            leaveApplyService.updateCert(id, dataUrl);
        } catch (RuntimeException e) {
            return ResponseResult.failure(e.getMessage());
        }
        return ResponseResult.success(dataUrl);
    }

    @PutMapping("/cert")
    public ResponseResult<Void> updateCert(@RequestParam("id") Integer id,
                                          @RequestParam("medicalCertUrl") String medicalCertUrl) {
        try {
            leaveApplyService.updateCert(id, medicalCertUrl);
        } catch (RuntimeException e) {
            return ResponseResult.failure(e.getMessage());
        }
        return ResponseResult.success(null);
    }

    private String guessMime(String name) {
        if (name.endsWith(".jpg") || name.endsWith(".jpeg")) return "image/jpeg";
        if (name.endsWith(".gif")) return "image/gif";
        if (name.endsWith(".bmp")) return "image/bmp";
        if (name.endsWith(".webp")) return "image/webp";
        return "image/png";
    }
}