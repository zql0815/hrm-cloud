package com.hrm.backend.entity;

import lombok.Data;

import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * 排班表实体类（定义上下班标准时间）
 */
@Data
public class SysSchedule {

    /** 主键ID */
    private Long id;

    /** 排班名称（如"标准朝九晚六"） */
    private String scheduleName;

    /** 上班时间（如09:00:00） */
    private LocalTime startTime;

    /** 下班时间（如18:00:00） */
    private LocalTime endTime;

    /** 午休开始时间 */
    private LocalTime lunchStart;

    /** 午休结束时间 */
    private LocalTime lunchEnd;

    /** 迟到宽容分钟（超过才算迟到） */
    private Integer lateTolerance;

    /** 早退宽容分钟（超过才算早退） */
    private Integer earlyTolerance;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

    /** 逻辑删除标识：0-未删除，1-已删除 */
    private Integer isDeleted;
}