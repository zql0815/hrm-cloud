package com.hrm.common.entity;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 工作日历表实体类（标记工作日/休息日/节假日，用于计算请假/加班工作日）
 */
@Data
public class SysWorkCalendar {

    /** 主键ID */
    private Long id;

    /** 日期 */
    private LocalDate calendarDate;

    /** 月份（冗余字段，数据库自动生成，方便按月查询） */
    private String calendarMonth;

    /** 日期类型：0-休息日（周末），1-工作日，2-法定节假日，3-调休工作日 */
    private Integer type;

    /** 适用部门ID：0-全局（全员生效），其他值表示仅对该部门生效 */
    private Long deptId;

    /** 备注（如"春节"、"国庆调休上班"） */
    private String remark;

    /** 创建时间 */
    private LocalDateTime createTime;
}