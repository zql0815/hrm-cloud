package com.hrm.client.service;

import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class SsePushService {

    private final Map<Long, SseEmitter> emitters = new ConcurrentHashMap<>();

    public SseEmitter connect(Long userId) {
        disconnect(userId);
        SseEmitter emitter = new SseEmitter(0L);
        emitters.put(userId, emitter);
        System.out.println("[SSE] 用户 " + userId + " 建立连接，当前在线用户数=" + emitters.size());
        emitter.onCompletion(() -> {
            emitters.remove(userId);
            System.out.println("[SSE] 用户 " + userId + " 连接完成，当前在线用户数=" + emitters.size());
        });
        emitter.onTimeout(() -> {
            emitters.remove(userId);
            System.out.println("[SSE] 用户 " + userId + " 连接超时");
        });
        emitter.onError(e -> {
            emitters.remove(userId);
            System.out.println("[SSE] 用户 " + userId + " 连接错误: " + e.getMessage());
        });
        try {
            emitter.send(SseEmitter.event().name("hello").data("{\"ok\":true}"));
        } catch (IOException ignored) {}
        return emitter;
    }

    public void disconnect(Long userId) {
        SseEmitter old = emitters.remove(userId);
        if (old != null) {
            try { old.complete(); } catch (Exception ignored) {}
            System.out.println("[SSE] 用户 " + userId + " 主动断开连接");
        }
    }

    public void push(Long userId, Object payload) {
        SseEmitter emitter = emitters.get(userId);
        if (emitter == null) {
            System.out.println("[SSE] 推送跳过：用户 " + userId + " 未在线（没有建立EventSource连接）");
            return;
        }
        try {
            emitter.send(SseEmitter.event().name("notify").data(payload));
            System.out.println("[SSE] 推送成功 -> 用户 " + userId + " payload=" + payload);
        } catch (IOException e) {
            emitters.remove(userId);
            System.out.println("[SSE] 推送失败 -> 用户 " + userId + " error=" + e.getMessage() + "，已移除连接");
        }
    }
}