package com.hrm.backend.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class SysMenu {
    private Integer id;//菜单id
    private Integer parentId;//父菜单id
    private String menuName;//菜单名称
    private Integer menuType;//菜单类型（1目录，2菜单）
    private String path;//路由地址
    private String component;//前端组件路径
    private String perms;//权限标识
    private String icon;//菜单图标
    private Integer sort;//排序号
    private Integer visible;//是否显示（1显示，0隐藏）
    private Integer status;//菜单状态（1正常，0禁用）
    private LocalDateTime createTime;//创建时间
    private LocalDateTime updateTime;//更新时间
    private Integer isDeleted;//是否删除（0未删除，1已删除）
}
