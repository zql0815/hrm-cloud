package com.hrm.common.service;

import com.github.pagehelper.PageInfo;
import com.hrm.common.dto.SysLogQueryDTO;
import com.hrm.common.entity.SysLog;

public interface SysLogService {

    void save(SysLog sysLog);

    PageInfo<SysLog> page(SysLogQueryDTO query);

    /** 清理 keepDays 天之前的日志，返回删除条数 */
    int cleanBefore(int keepDays);
}