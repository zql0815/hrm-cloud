package com.hrm.client.controller;

import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.SysMessage;
import com.hrm.common.mapper.SysMessageMapper;
import com.hrm.common.mapper.SysUserMapper;
import com.hrm.client.service.ApprovalNotifyService;
import com.hrm.client.service.SsePushService;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.*;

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

    /** 按业务键把同一公告/单据在该用户名下的所有消息批量标已读（含历史重复条） */
    @PostMapping("/readByBiz")
    public ResponseResult<Void> markReadByBiz(@RequestParam Long userId,
                                              @RequestParam String bizType,
                                              @RequestParam Long bizId) {
        messageMapper.markReadByBiz(userId, bizType, bizId);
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
    @Transactional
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

        if ("APPROVE".equalsIgnoreCase(msg.getMsgType()) || "REJECT".equalsIgnoreCase(msg.getMsgType())) {
            String action = "APPROVE".equalsIgnoreCase(msg.getMsgType()) ? "APPROVE" : "REJECT";
            approvalNotifyService.sendApprovalEmail(receiverId, msg.getBizType(), action, msg.getContent());
        }

        final Long msgId = msg.getId();
        final Map<String, Object> pushPayload = buildNotifyPush(msg, receiverId);
        pushAfterCommit(receiverId, pushPayload, msgId);

        return ResponseResult.success(null);
    }

    @PostMapping("/internal/broadcast")
    @Transactional
    public ResponseResult<Map<String, Integer>> broadcast(@RequestBody Map<String, Object> params) {
        String title = (String) params.getOrDefault("title", "系统公告");
        String content = (String) params.getOrDefault("content", "");
        String msgType = (String) params.getOrDefault("msgType", "公告");
        String bizType = (String) params.getOrDefault("bizType", "NOTICE");
        Long bizId = params.get("bizId") != null ? Long.valueOf(params.get("bizId").toString()) : null;

        List<Long> userIds = sysUserMapper.selectAllIds();
        int count = 0;

        Map<Long, List<Long>> userIdToMsgIds = new HashMap<>();
        for (Long userId : userIds) {
            /* 公告按业务键幂等：同一用户同一公告已入库就不再重复插入，避免多次发布/重发产生重复消息 */
            if (bizId != null && messageMapper.countByBiz(userId, bizType, bizId) > 0) {
                continue;
            }
            SysMessage msg = new SysMessage();
            msg.setReceiverId(userId);
            msg.setTitle(title);
            msg.setContent(content);
            msg.setMsgType(msgType);
            msg.setBizType(bizType);
            msg.setBizId(bizId);
            messageMapper.insert(msg);
            userIdToMsgIds.computeIfAbsent(userId, k -> new ArrayList<>()).add(msg.getId());
            count++;
        }
        System.out.println("[MSG] 公告入库完成 -> title=" + title + " 共 " + count + " 人");

        List<Map<String, Object>> pushPayloads = new ArrayList<>();
        for (Map.Entry<Long, List<Long>> entry : userIdToMsgIds.entrySet()) {
            Map<String, Object> push = new HashMap<>();
            push.put("title", title);
            push.put("content", content);
            push.put("msgType", msgType);
            push.put("bizType", bizType);
            push.put("bizId", bizId);
            push.put("popup", true);
            push.put("_receiverId", entry.getKey());
            push.put("_firstMsgId", entry.getValue().get(0));
            pushPayloads.add(push);
        }
        broadcastAfterCommit(pushPayloads);

        Map<String, Integer> result = new HashMap<>();
        result.put("count", count);
        return ResponseResult.success(result);
    }

    /** 管理员端改了工作日历后调用：向所有在线员工广播 calendar 事件，前端收到后重拉日历 */
    @PostMapping("/internal/calendar")
    public ResponseResult<Void> internalCalendar(@RequestBody(required = false) Map<String, Object> params) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("yearMonth", params == null ? null : params.get("yearMonth"));
        payload.put("deptId", params == null ? null : params.get("deptId"));
        payload.put("source", params == null ? "calendar" : params.getOrDefault("source", "calendar"));
        payload.put("ts", System.currentTimeMillis());
        System.out.println("[MSG] 收到工作日历变更 -> " + payload);
        ssePushService.broadcast("calendar", payload);
        return ResponseResult.success(null);
    }

    @DeleteMapping("/internal/business")
    @Transactional
    public ResponseResult<Map<String, Integer>> deleteByBiz(@RequestParam String bizType,
                                                            @RequestParam Long bizId) {
        int count = messageMapper.deleteByBizTypeAndBizId(bizType, bizId);
        List<Long> allUserIds = sysUserMapper.selectAllIds();

        List<Map<String, Object>> pushPayloads = new ArrayList<>();
        for (Long uid : allUserIds) {
            Map<String, Object> push = new HashMap<>();
            push.put("action", "biz_deleted");
            push.put("bizType", bizType);
            push.put("bizId", bizId);
            push.put("_receiverId", uid);
            pushPayloads.add(push);
        }

        broadcastAfterCommitWithUnread(pushPayloads);

        System.out.println("[MSG] 删除业务关联消息 -> bizType=" + bizType + " bizId=" + bizId + " count=" + count);
        Map<String, Integer> result = new HashMap<>();
        result.put("count", count);
        return ResponseResult.success(result);
    }

    private Map<String, Object> buildNotifyPush(SysMessage msg, Long receiverId) {
        Map<String, Object> push = new HashMap<>();
        push.put("id", msg.getId());
        push.put("title", msg.getTitle());
        push.put("content", msg.getContent());
        push.put("msgType", msg.getMsgType());
        push.put("bizType", msg.getBizType());
        push.put("bizId", msg.getBizId());
        push.put("_receiverId", receiverId);
        return push;
    }

    private void pushAfterCommit(Long receiverId, Map<String, Object> push, Long msgId) {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    Map<String, Object> finalPush = new HashMap<>(push);
                    finalPush.put("unread", messageMapper.countUnread(receiverId));
                    ssePushService.push(receiverId, finalPush);
                    System.out.println("[MSG] afterCommit SSE推送 -> userId=" + receiverId + " msgId=" + msgId + " unread=" + finalPush.get("unread"));
                }
            });
        } else {
            push.put("unread", messageMapper.countUnread(receiverId));
            ssePushService.push(receiverId, push);
        }
    }

    private void broadcastAfterCommit(List<Map<String, Object>> pushPayloads) {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    for (Map<String, Object> p : pushPayloads) {
                        Long uid = (Long) p.remove("_receiverId");
                        Long firstMsgId = (Long) p.remove("_firstMsgId");
                        p.put("id", firstMsgId);
                        p.put("unread", messageMapper.countUnread(uid));
                        try {
                            ssePushService.push(uid, p);
                        } catch (Exception ex) {
                            System.err.println("[MSG] afterCommit SSE推送失败 -> userId=" + uid + " err=" + ex.getMessage());
                        }
                    }
                    System.out.println("[MSG] afterCommit 公告广播完成 -> 共推 " + pushPayloads.size() + " 人");
                }
            });
        } else {
            for (Map<String, Object> p : pushPayloads) {
                Long uid = (Long) p.remove("_receiverId");
                Long firstMsgId = (Long) p.remove("_firstMsgId");
                p.put("id", firstMsgId);
                p.put("unread", messageMapper.countUnread(uid));
                ssePushService.push(uid, p);
            }
        }
    }

    private void broadcastAfterCommitWithUnread(List<Map<String, Object>> pushPayloads) {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    for (Map<String, Object> p : pushPayloads) {
                        Long uid = (Long) p.remove("_receiverId");
                        p.put("unread", messageMapper.countUnread(uid));
                        try {
                            ssePushService.push(uid, p);
                        } catch (Exception ex) {
                            System.err.println("[MSG] afterCommit biz_deleted推送失败 -> userId=" + uid + " err=" + ex.getMessage());
                        }
                    }
                }
            });
        } else {
            for (Map<String, Object> p : pushPayloads) {
                Long uid = (Long) p.remove("_receiverId");
                p.put("unread", messageMapper.countUnread(uid));
                ssePushService.push(uid, p);
            }
        }
    }
}