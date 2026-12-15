package com.hrm.common.entity;

import lombok.Data;

import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
public class SysSchedule {

    private Long id;// 主键Id

    private String scheduleName;// 排班名称（如"标准朝九晚六"）

    private LocalTime startTime;// 上班时间（如09:00:00）

    private LocalTime endTime;// 下班时间（如18:00:00）

    private LocalTime lunchStart;// 午休开始时间

    private LocalTime lunchEnd;// 午休结束时间

    private Integer lateTolerance;// 迟到宽容分钟（超过才算迟到）

    private Integer earlyTolerance;// 早退宽容分钟（超过才算早退）

    private LocalTime clockInDeadline;// 上班卡截止时间（超过则无法自行打卡，需补卡）

    private LocalTime clockOutDeadline;// 下班卡截止时间（超过则无法自行打卡，需补卡）

    private Integer needClock;// 是否需要打卡：0-否，1-是

    private Integer clockTimes;// 每天打卡次数：2-上下班各一次，4-上下班+午休各两次

    private LocalDateTime createTime;// 创建时间

    private LocalDateTime updateTime;// 更新时间

    private Integer isDeleted;// 逻辑删除标识：0-未删除，1-已删除
}