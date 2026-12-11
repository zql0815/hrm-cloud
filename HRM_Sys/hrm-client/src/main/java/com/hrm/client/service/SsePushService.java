package com.hrm.client.service;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Service
public class SsePushService {

    private final Map<Long, SseEmitter> emitters = new ConcurrentHashMap<>();

    /* 心跳：每 15 秒给所有连接发一次注释帧。
       作用有两个：一是让 Nginx/浏览器/系统代理别把长连接判成空闲掐掉；
       二是写失败就能立刻发现这条连接已经死了，及时清掉，避免“看着在线其实收不到”。 */
    private final ScheduledExecutorService heartbeat =
            Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "sse-heartbeat");
                t.setDaemon(true);
                return t;
            });

    @PostConstruct
    public void startHeartbeat() {
        heartbeat.scheduleAtFixedRate(() -> {
            if (emitters.isEmpty()) return;
            emitters.forEach((userId, emitter) -> {
                try {
                    emitter.send(SseEmitter.event().comment("ping"));
                } catch (Exception e) {
                    emitters.remove(userId);
                    try { emitter.complete(); } catch (Exception ignored) {}
                    System.out.println("[SSE] 心跳失败，清理用户 " + userId + " 的僵尸连接");
                }
            });
        }, 15, 15, TimeUnit.SECONDS);
    }

    @PreDestroy
    public void stopHeartbeat() {
        heartbeat.shutdownNow();
    }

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

    /* 广播：给所有在线用户推一个自定义事件（比如工作日历变更）。
       没有指定收件人的场景用它，前端对应 addEventListener(事件名)。 */
    public void broadcast(String eventName, Object payload) {
        if (emitters.isEmpty()) {
            System.out.println("[SSE] 广播跳过：" + eventName + "，当前无在线用户");
            return;
        }
        int ok = 0;
        for (Map.Entry<Long, SseEmitter> entry : emitters.entrySet()) {
            try {
                entry.getValue().send(SseEmitter.event().name(eventName).data(payload));
                ok++;
            } catch (Exception e) {
                emitters.remove(entry.getKey());
                try { entry.getValue().complete(); } catch (Exception ignored) {}
                System.out.println("[SSE] 广播失败，清理用户 " + entry.getKey() + " error=" + e.getMessage());
            }
        }
        System.out.println("[SSE] 广播 " + eventName + " 完成，成功 " + ok + " 人，payload=" + payload);
    }
}