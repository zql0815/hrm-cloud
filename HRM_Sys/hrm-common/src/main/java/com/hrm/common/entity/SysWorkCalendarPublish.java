package com.hrm.common.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 工作日历发布快照：每次"发布"把该月该范围的生效排班整月存一份，
 * 门户只认最近一次发布的快照，管理端草稿改动在再次发布前不影响员工端。
 */
@Data
public class SysWorkCalendarPublish {

    /** 主键ID */
    private Long id;

    /** 月份 yyyy-MM */
    private String calendarMonth;

    /** 部门ID，0 表示全公司 */
    private Long deptId;

    /** 发布时刻的生效排班（紧凑 JSON） */
    private String snapshot;

    /** 发布人 */
    private String publishBy;

    /** 发布时间 */
    private LocalDateTime publishTime;
}
