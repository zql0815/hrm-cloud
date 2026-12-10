package com.hrm.client.controller;

import com.hrm.client.service.BusinessTripReimburseService;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.BusinessTripReimburse;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/reimburse/trip")
public class BusinessTripReimburseController {

    private final BusinessTripReimburseService service;

    public BusinessTripReimburseController(BusinessTripReimburseService service) {
        this.service = service;
    }

    @PostMapping("/submit")
    public ResponseResult<Void> submit(@RequestBody BusinessTripReimburse reimburse) {
        service.submit(reimburse);
        return ResponseResult.success(null);
    }

    @PutMapping("/edit")
    public ResponseResult<Void> edit(@RequestBody BusinessTripReimburse reimburse) {
        service.edit(reimburse);
        return ResponseResult.success(null);
    }

    @DeleteMapping("/{id}")
    public ResponseResult<Void> delete(@PathVariable Long id) {
        service.deleteById(id);
        return ResponseResult.success(null);
    }

    @GetMapping("/{id}")
    public ResponseResult<BusinessTripReimburse> getById(@PathVariable Long id) {
        return ResponseResult.success(service.getById(id));
    }

    @GetMapping("/mine")
    public ResponseResult<List<BusinessTripReimburse>> getMine(@RequestParam Long userId) {
        return ResponseResult.success(service.getMine(userId));
    }

    @GetMapping("/all")
    public ResponseResult<List<BusinessTripReimburse>> getAll() {
        return ResponseResult.success(service.getAll());
    }
}