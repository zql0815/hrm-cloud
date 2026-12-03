package com.hrm.admin.controller;

import com.github.pagehelper.PageInfo;
import com.hrm.admin.service.SysPostService;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.SysPost;
import com.hrm.common.entity.SysUser;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/system/post")
public class SysPostController {

    private final SysPostService sysPostService;

    public SysPostController(SysPostService sysPostService) {
        this.sysPostService = sysPostService;
    }

    @GetMapping("/list")
    public ResponseResult<PageInfo<SysPost>> list(
            @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize,
            @RequestParam(value = "deptId", required = false) Long deptId,
            @RequestParam(value = "postName", required = false) String postName,
            @RequestParam(value = "status", required = false) Integer status) {
        return ResponseResult.success(sysPostService.pagePosts(pageNum, pageSize, deptId, postName, status));
    }

    @GetMapping("/all")
    public ResponseResult<List<SysPost>> all() {
        return ResponseResult.success(sysPostService.listPosts());
    }

    @GetMapping("/{id}")
    public ResponseResult<SysPost> getById(@PathVariable("id") Long id) {
        return ResponseResult.success(sysPostService.getById(id));
    }

    @PostMapping
    public ResponseResult<Void> add(@RequestBody SysPost post) {
        sysPostService.add(post);
        return ResponseResult.success(null);
    }

    @PutMapping
    public ResponseResult<Void> update(@RequestBody SysPost post) {
        sysPostService.update(post);
        return ResponseResult.success(null);
    }

    @DeleteMapping("/{id}")
    public ResponseResult<Void> delete(@PathVariable("id") Long id) {
        sysPostService.delete(id);
        return ResponseResult.success(null);
    }

    @PutMapping("/{id}/status")
    public ResponseResult<Void> updateStatus(@PathVariable("id") Long id, @RequestBody Map<String, Integer> body) {
        sysPostService.updateStatus(id, body.get("status"));
        return ResponseResult.success(null);
    }

    @GetMapping("/{id}/users")
    public ResponseResult<List<SysUser>> getUsers(@PathVariable("id") Long id) {
        return ResponseResult.success(sysPostService.getUsersByPostId(id));
    }
}