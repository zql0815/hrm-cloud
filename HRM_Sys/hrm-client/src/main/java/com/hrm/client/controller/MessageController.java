package com.hrm.client.controller;

import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.SysMessage;
import com.hrm.common.mapper.SysMessageMapper;
import com.hrm.common.mapper.SysUserMapper;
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
    private final SysUserMapper sysUserMapper;
    private final SsePushService ssePushService;
    private final ApprovalNotifyService approvalNotifyService;

    public MessageController(SysMessageMapper messageMapper,
                             SysUserMapper sysUserMapper,
                             SsePushService ssePushService,
                             ApprovalNotifyService approvalNotifyService) {
        this.messageMapper = messageMapper;
        this.sysUserMapper = sysUserMapper;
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

    @DeleteMapping("/{id}")
    public ResponseResult<Void> delete(@PathVariable Long id) {
        messageMapper.deleteById(id);
        return ResponseResult.success(null);
    }

    @DeleteMapping("/all")
    public ResponseResult<Void> deleteAll(@RequestParam Long userId) {
        messageMapper.deleteByReceiver(userId);
        return ResponseResult.success(null);
    }

    /** 只清已读：未读的公告/审批结果保留，避免误删还没看的 */
    @DeleteMapping("/read")
    public ResponseResult<Void> deleteRead(@RequestParam Long userId) {
        messageMapper.deleteReadByReceiver(userId);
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

    @PostMapping("/internal/broadcast")
    public ResponseResult<Map<String, Integer>> broadcast(@RequestBody Map<String, Object> params) {
        String title = (String) params.getOrDefault("title", "系统公告");
        String content = (String) params.getOrDefault("content", "");
        String msgType = (String) params.getOrDefault("msgType", "公告");
        String bizType = (String) params.getOrDefault("bizType", "NOTICE");
        Long bizId = params.get("bizId") != null ? Long.valueOf(params.get("bizId").toString()) : null;

        List<Long> userIds = sysUserMapper.selectAllIds();
        int count = 0;
        for (Long userId : userIds) {
            SysMessage msg = new SysMessage();
            msg.setReceiverId(userId);
            msg.setTitle(title);
            msg.setContent(content);
            msg.setMsgType(msgType);
            msg.setBizType(bizType);
            msg.setBizId(bizId);
            messageMapper.insert(msg);

            Map<String, Object> push = new HashMap<>();
            push.put("id", msg.getId());
            push.put("title", title);
            push.put("content", content);
            push.put("msgType", msgType);
            push.put("bizType", bizType);
            push.put("bizId", bizId);
            push.put("unread", messageMapper.countUnread(userId));
            push.put("popup", true);
            ssePushService.push(userId, push);
            count++;
        }
        System.out.println("[MSG] 公告广播完成 -> title=" + title + " 共推 " + count + " 人");
        Map<String, Integer> result = new HashMap<>();
        result.put("count", count);
        return ResponseResult.success(result);
    }
}