package com.hrm.admin.service;

import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.SysNotice;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

/**
 * 公告广播：把已发布的公告推给员工门户（hrm-client），由它入库 + SSE 实时推给在线用户。
 * 直接用 RestTemplate 走 HTTP，admin 和 client 是两个独立进程，不做进程内调用。
 */
@Service
public class NoticeBroadcastService {

    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${hrm.client.base-url:http://localhost:8080}")
    private String clientBaseUrl;

    /** 发布公告：入库到每个员工的消息中心，并在同一个事务提交后推 SSE */
    public void broadcast(SysNotice notice) {
        if (notice == null || notice.getId() == null) return;
        try {
            String type = notice.getNoticeType() != null && !notice.getNoticeType().trim().isEmpty()
                    ? notice.getNoticeType().trim() : "公告";

            Map<String, Object> body = new HashMap<>();
            /* 类型拼在标题前面，前台按“类型：标题”拆成胶囊 + 标题 */
            body.put("title", type + "：" + notice.getTitle());
            body.put("content", notice.getContent());
            body.put("msgType", type);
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
            System.err.println("[NOTICE] 公告广播失败（client 可能未启动）-> "
                    + notice.getTitle() + " err=" + e.getMessage());
        }
    }
}