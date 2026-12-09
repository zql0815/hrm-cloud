package com.hrm.common.service;

import com.hrm.common.dto.LoginVO;

/**
 * 一次性登录票据：用于跨端口把登录态安全带到管理端，避免把原始 token 拼到地址栏
 */
public interface TicketService {

    /** 生成一次性票据并暂存登录信息，返回票据编号 */
    String issueTicket(LoginVO vo);

    /** 凭票据取出登录信息，取出后立即作废（只能用一次） */
    LoginVO consumeTicket(String ticket);
}
