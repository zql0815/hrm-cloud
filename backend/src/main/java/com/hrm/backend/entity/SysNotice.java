package com.hrm.backend.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class SysNotice {
    private Integer id;//通知id
    private String title;//通知标题
    private String content;//通知内容
    private String noticeType;//通知类型
    private Integer publishStatus;//发布状态（1已发布，0未发布）
    private LocalDateTime publishTime;//发布时间
    private Integer createBy;//创建人id
    private LocalDateTime createTime;//创建时间
    private LocalDateTime updateTime;//更新时间
    private Integer isDeleted;//是否删除（0未删除，1已删除）

}
