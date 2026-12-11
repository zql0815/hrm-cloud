package com.hrm.admin.controller;

import com.hrm.admin.service.NoticeBroadcastService;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.SysNotice;
import com.hrm.common.mapper.SysNoticeMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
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
    private final NoticeBroadcastService noticeBroadcastService;
    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${hrm.client.base-url:http://localhost:8080}")
    private String clientBaseUrl;

    public SysNoticeController(SysNoticeMapper sysNoticeMapper, NoticeBroadcastService noticeBroadcastService) {
        this.sysNoticeMapper = sysNoticeMapper;
        this.noticeBroadcastService = noticeBroadcastService;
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
            publishAfterCommit(notice);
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
            publishAfterCommit(notice);
        }
        return ResponseResult.success(null);
    }

    @DeleteMapping("/{id}")
    public ResponseResult<Void> delete(@PathVariable("id") Long id) {
        sysNoticeMapper.deleteById(id);
        syncDeleteMessages(id);
        return ResponseResult.success(null);
    }

    @PostMapping("/{id}/publish")
    @Transactional
    public ResponseResult<Void> publish(@PathVariable("id") Long id) {
        sysNoticeMapper.updateStatus(id, 1);
        SysNotice notice = sysNoticeMapper.selectById(id);
        if (notice != null) {
            publishAfterCommit(notice);
        }
        return ResponseResult.success(null);
    }

    @PostMapping("/{id}/offline")
    public ResponseResult<Void> offline(@PathVariable("id") Long id) {
        sysNoticeMapper.updateStatus(id, 0);
        syncDeleteMessages(id);
        return ResponseResult.success(null);
    }

    private void publishAfterCommit(SysNotice notice) {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    noticeBroadcastService.broadcast(notice);
                }
            });
        } else {
            noticeBroadcastService.broadcast(notice);
        }
    }

    private void syncDeleteMessages(Long noticeId) {
        try {
            String url = clientBaseUrl + "/message/internal/business"
                    + "?bizType=NOTICE&bizId=" + noticeId;
            ResponseEntity<ResponseResult<Map<String, Integer>>> resp = restTemplate.exchange(
                    url, HttpMethod.DELETE, null,
                    new ParameterizedTypeReference<ResponseResult<Map<String, Integer>>>() {});
            if (resp.getBody() != null && resp.getBody().getData() != null) {
                System.out.println("[NOTICE] 已同步删除消息中心关联消息 -> 公告ID=" + noticeId
                        + " 共删 " + resp.getBody().getData().get("count") + " 条");
            }
        } catch (Exception e) {
            System.err.println("[NOTICE] 同步删除消息中心失败（client可能未启动）-> 公告ID=" + noticeId
                    + " err=" + e.getMessage());
        }
    }
}