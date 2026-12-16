package com.hrm.client.controller;

import com.hrm.client.service.RegularApplyService;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.RegularApply;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/regularApply")
public class RegularApplyController {

    private final RegularApplyService regularService;

    public RegularApplyController(RegularApplyService regularService) {
        this.regularService = regularService;
    }

    @PostMapping("/apply")
    public ResponseResult<Void> apply(@RequestBody RegularApply regularApply) {
        regularService.add(regularApply);
        return ResponseResult.success(null);
    }

    @PutMapping("/reedit")
    public ResponseResult<Void> reedit(@RequestBody RegularApply regularApply) {
        regularService.edit(regularApply);
        return ResponseResult.success(regularApply);
    }

    @GetMapping("/{id}")
    public ResponseResult<RegularApply> getById(@PathVariable Long id) {
        return ResponseResult.success(regularService.getById(id));
    }

    @GetMapping("/mine")
    public ResponseResult<List<RegularApply>> getMine(@RequestParam("userId") Long userId) {
        return ResponseResult.success(regularService.getMine(userId));
    }

    @GetMapping("/all")
    public ResponseResult<List<RegularApply>> getAll() {
        return ResponseResult.success(regularService.getAll());
    }

    @DeleteMapping("/{id}")
    public ResponseResult<Void> cancel(@PathVariable Long id) {
        regularService.cancel(id);
        return ResponseResult.success(null);
    }
}
