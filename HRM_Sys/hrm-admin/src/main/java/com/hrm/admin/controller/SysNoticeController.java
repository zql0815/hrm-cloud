package com.hrm.admin.controller;

import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.SysNotice;
import com.hrm.common.mapper.SysNoticeMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/system/notice")
public class SysNoticeController {

    private final SysNoticeMapper sysNoticeMapper;
    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${hrm.client.base-url:http://localhost:8080}")
    private String clientBaseUrl;

    public SysNoticeController(SysNoticeMapper sysNoticeMapper) {
        this.sysNoticeMapper = sysNoticeMapper;
    }

    @GetMapping("/list")
    public ResponseResult<List<SysNotice>> list() {
        return ResponseResult.success(sysNoticeMapper.selectAll());
    }

    @GetMapping("/{id}")
    public ResponseResult<SysNotice> getById(@PathVariable("id") Long id) {
        return ResponseResult.success(sysNoticeMapper.selectById(id));
    }

    @PostMapping
    @Transactional
    public ResponseResult<Void> add(@RequestBody SysNotice notice) {
        if (notice.getPublishStatus() == null) notice.setPublishStatus(0);
        if (notice.getPublishStatus() == 1) {
            notice.setPublishTime(LocalDateTime.now());
        }
        sysNoticeMapper.insert(notice);
        if (notice.getPublishStatus() == 1) {
            broadcast(notice);
        }
        return ResponseResult.success(null);
    }

    @PutMapping
    @Transactional
    public ResponseResult<Void> update(@RequestBody SysNotice notice) {
        SysNotice old = sysNoticeMapper.selectById(notice.getId());
        if (old == null) return ResponseResult.failure(null, "公告不存在");
        boolean justPublished = old.getPublishStatus() != 1
                && notice.getPublishStatus() != null
                && notice.getPublishStatus() == 1;
        if (justPublished) {
            notice.setPublishTime(LocalDateTime.now());
        } else if (notice.getPublishTime() == null) {
            notice.setPublishTime(old.getPublishTime());
        }
        sysNoticeMapper.update(notice);
        if (justPublished) {
            broadcast(notice);
        }
        return ResponseResult.success(null);
    }

    @DeleteMapping("/{id}")
    public ResponseResult<Void> delete(@PathVariable("id") Long id) {
        sysNoticeMapper.deleteById(id);
        return ResponseResult.success(null);
    }

    @PostMapping("/{id}/publish")
    @Transactional
    public ResponseResult<Void> publish(@PathVariable("id") Long id) {
        sysNoticeMapper.updateStatus(id, 1);
        SysNotice notice = sysNoticeMapper.selectById(id);
        if (notice != null) {
            broadcast(notice);
        }
        return ResponseResult.success(null);
    }

    @PostMapping("/{id}/offline")
    public ResponseResult<Void> offline(@PathVariable("id") Long id) {
        sysNoticeMapper.updateStatus(id, 0);
        return ResponseResult.success(null);
    }

    private void broadcast(SysNotice notice) {
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("title", (notice.getNoticeType() != null ? notice.getNoticeType() : "公告")
                    + "：" + notice.getTitle());
            body.put("content", notice.getContent());
            body.put("msgType", notice.getNoticeType() != null ? notice.getNoticeType() : "公告");
            body.put("bizType", "NOTICE");
            body.put("bizId", notice.getId());

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);

            String url = clientBaseUrl + "/message/internal/broadcast";
            ResponseEntity<ResponseResult<Map<String, Integer>>> resp = restTemplate.exchange(
                    url, HttpMethod.POST, entity,
                    new ParameterizedTypeReference<ResponseResult<Map<String, Integer>>>() {});
            if (resp.getBody() != null && resp.getBody().getData() != null) {
                System.out.println("[NOTICE] 公告广播成功 -> " + notice.getTitle()
                        + " 推送到 " + resp.getBody().getData().get("count") + " 人");
            }
        } catch (Exception e) {
            System.err.println("[NOTICE] 公告广播失败（client可能未启动）-> " + e.getMessage()
                    + " 公告标题=" + notice.getTitle());
        }
    }
}