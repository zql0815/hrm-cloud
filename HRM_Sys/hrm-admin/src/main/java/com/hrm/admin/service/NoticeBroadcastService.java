package com.hrm.admin.service;

import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.SysNotice;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

@Service
public class NoticeBroadcastService {

    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${hrm.client.base-url:http://localhost:8080}")
    private String clientBaseUrl;

    @Async
    public void broadcast(SysNotice notice) {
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