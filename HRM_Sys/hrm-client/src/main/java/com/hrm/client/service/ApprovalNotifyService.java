package com.hrm.client.service;

import com.hrm.common.entity.SysUser;
import com.hrm.common.mapper.SysUserMapper;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class ApprovalNotifyService {

    private final JavaMailSender mailSender;
    private final SysUserMapper userMapper;

    public ApprovalNotifyService(JavaMailSender mailSender, SysUserMapper userMapper) {
        this.mailSender = mailSender;
        this.userMapper = userMapper;
    }

    public void sendApprovalEmail(Long userId, String applyType, String action, String remark) {
        if (userId == null) return;
        SysUser user = userMapper.selectById(userId.intValue());
        if (user == null || user.getEmail() == null || user.getEmail().isBlank()) {
            System.out.println("[EMAIL] 用户无邮箱，跳过邮件发送 userId=" + userId);
            return;
        }

        String typeLabel = typeLabel(applyType);
        String actionLabel = "APPROVE".equals(action) ? "已通过" : "已驳回";
        String subject = "【HRM人事系统】您的" + typeLabel + "申请" + actionLabel;
        String text = "您好 " + (user.getRealName() != null ? user.getRealName() : "用户") + "：\n\n"
                + "您提交的【" + typeLabel + "申请】" + actionLabel + "了。\n"
                + (remark != null && !remark.trim().isEmpty() ? "审批意见：" + remark + "\n" : "")
                + "\n请登录 HRM 系统查看详情。\n\n"
                + "HRM 人事系统";

        new Thread(() -> {
            try {
                SimpleMailMessage msg = new SimpleMailMessage();
                msg.setFrom("2493471782@qq.com");
                msg.setTo(user.getEmail());
                msg.setSubject(subject);
                msg.setText(text);
                mailSender.send(msg);
                System.out.println("[EMAIL] 邮件发送成功 -> " + user.getEmail() + " title=" + subject);
            } catch (Exception e) {
                System.err.println("[EMAIL] 邮件发送失败 -> " + user.getEmail() + " error=" + e.getMessage());
                e.printStackTrace();
            }
        }).start();
    }

    private String typeLabel(String applyType) {
        if (applyType == null) return "申请";
        switch (applyType.toUpperCase()) {
            case "OVERTIME": return "加班";
            case "TRIP": return "出差";
            case "LEAVE": return "请假";
            case "CLOCK_REPAIR": return "补卡";
            default: return "申请";
        }
    }
}