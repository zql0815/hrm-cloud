package com.hrm.common.entity;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
//菜单/权限表（支持动态路由+按钮权限）
public class SysMenu {
    private Long id; //主键ID
    private Long parentId; //父菜单ID (0为顶级)
    private String menuName; //菜单/权限名称
    private Integer menuType; //类型：0目录 1菜单 2按钮权限
    private String path; //前端路由路径 (菜单用)
    private String component; //前端组件路径 (菜单用)
    private String perms; //权限标识 (按钮用, 如approval:submit)
    private String icon; //菜单图标
    private Integer sort; //排序
    private Integer visible; //是否可见: 0隐藏 1显示
    private Integer status; //状态
    private LocalDateTime createTime; //创建时间
    private LocalDateTime updateTime; //更新时间
    private Integer isDeleted; //逻辑删除

    private List<SysMenu> children;
}