package com.hrm.client.controller;

import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.SysMessage;
import com.hrm.common.mapper.SysMessageMapper;
import com.hrm.client.service.ApprovalNotifyService;
import com.hrm.client.service.SsePushService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/message")
public class MessageController {

    private final SysMessageMapper messageMapper;
    private final SsePushService ssePushService;
    private final ApprovalNotifyService approvalNotifyService;

    public MessageController(SysMessageMapper messageMapper, SsePushService ssePushService, ApprovalNotifyService approvalNotifyService) {
        this.messageMapper = messageMapper;
        this.ssePushService = ssePushService;
        this.approvalNotifyService = approvalNotifyService;
    }

    @GetMapping("/list")
    public ResponseResult<List<SysMessage>> list(@RequestParam Long userId) {
        return ResponseResult.success(messageMapper.selectByReceiver(userId));
    }

    @GetMapping("/unread")
    public ResponseResult<Map<String, Integer>> unread(@RequestParam Long userId) {
        int count = messageMapper.countUnread(userId);
        Map<String, Integer> m = new HashMap<>();
        m.put("unread", count);
        return ResponseResult.success(m);
    }

    @PostMapping("/read/{id}")
    public ResponseResult<Void> markRead(@PathVariable Long id) {
        messageMapper.markRead(id);
        return ResponseResult.success(null);
    }

    @PostMapping("/readAll")
    public ResponseResult<Void> markAllRead(@RequestParam Long userId) {
        messageMapper.markAllRead(userId);
        return ResponseResult.success(null);
    }

    @GetMapping("/sse")
    public SseEmitter sse(@RequestParam Long userId) {
        return ssePushService.connect(userId);
    }

    @PostMapping("/internal/notify")
    public ResponseResult<Void> notify(@RequestBody Map<String, Object> params) {
        Long receiverId = Long.valueOf(params.get("receiverId").toString());
        System.out.println("[MSG] 收到内部通知 -> receiverId=" + receiverId + " params=" + params);
        SysMessage msg = new SysMessage();
        msg.setReceiverId(receiverId);
        if (params.get("senderId") != null) msg.setSenderId(Long.valueOf(params.get("senderId").toString()));
        msg.setTitle((String) params.getOrDefault("title", "系统通知"));
        msg.setContent((String) params.getOrDefault("content", ""));
        msg.setMsgType((String) params.getOrDefault("msgType", "SYSTEM"));
        msg.setBizType((String) params.get("bizType"));
        if (params.get("bizId") != null) msg.setBizId(Long.valueOf(params.get("bizId").toString()));
        messageMapper.insert(msg);
        System.out.println("[MSG] 消息入库成功 id=" + msg.getId());

        Map<String, Object> push = new HashMap<>();
        push.put("id", msg.getId());
        push.put("title", msg.getTitle());
        push.put("content", msg.getContent());
        push.put("msgType", msg.getMsgType());
        push.put("bizType", msg.getBizType());
        push.put("bizId", msg.getBizId());
        push.put("unread", messageMapper.countUnread(receiverId));
        ssePushService.push(receiverId, push);
        System.out.println("[MSG] SSE推送 -> userId=" + receiverId + " unread=" + push.get("unread"));

        if ("APPROVE".equalsIgnoreCase(msg.getMsgType()) || "REJECT".equalsIgnoreCase(msg.getMsgType())) {
            String action = "APPROVE".equalsIgnoreCase(msg.getMsgType()) ? "APPROVE" : "REJECT";
            approvalNotifyService.sendApprovalEmail(receiverId, msg.getBizType(), action, msg.getContent());
        }

        return ResponseResult.success(null);
    }
}