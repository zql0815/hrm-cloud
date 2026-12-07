package com.hrm.client.controller;

import com.hrm.client.service.ResignationApplyService;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.ResignationApply;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/resignationApply")
public class ResignationApplyController {

    private final ResignationApplyService resignationService;

    public ResignationApplyController(ResignationApplyService resignationService) {
        this.resignationService = resignationService;
    }

    @PostMapping("/apply")
    public ResponseResult<Void> apply(@RequestBody ResignationApply resignationApply) {
        resignationService.add(resignationApply);
        return ResponseResult.success(null);
    }

    @PutMapping("/reedit")
    public ResponseResult<Void> reedit(@RequestBody ResignationApply resignationApply) {
        resignationService.edit(resignationApply);
        return ResponseResult.success(null);
    }

    @GetMapping("/{id}")
    public ResponseResult<ResignationApply> getById(@PathVariable Long id) {
        return ResponseResult.success(resignationService.getById(id));
    }

    @GetMapping("/mine")
    public ResponseResult<List<ResignationApply>> getMine(@RequestParam("userId") Long userId) {
        return ResponseResult.success(resignationService.getMine(userId));
    }

    @GetMapping("/all")
    public ResponseResult<List<ResignationApply>> getAll() {
        return ResponseResult.success(resignationService.getAll());
    }

    @DeleteMapping("/{id}")
    public ResponseResult<Void> cancel(@PathVariable Long id) {
        resignationService.cancel(id);
        return ResponseResult.success(null);
    }
}