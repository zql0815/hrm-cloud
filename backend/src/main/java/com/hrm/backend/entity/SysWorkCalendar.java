package com.hrm.backend.entity;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class SysWorkCalendar {

    private Long id;// 主键Id

    private LocalDate calendarDate;// 日期

    private String calendarMonth;// 月份（冗余字段，数据库自动生成，方便按月查询）

    private Integer type;// 日期类型：0-休息日（周末），1-工作日，2-法定节假日，3-调休工作日

    private String remark;// 备注（如"春节"、"国庆调休上班"）

    private LocalDateTime createTime;// 创建时间
}