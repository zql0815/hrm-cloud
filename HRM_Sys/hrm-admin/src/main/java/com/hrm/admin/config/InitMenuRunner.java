package com.hrm.admin.config;

import com.hrm.common.entity.SysMenu;
import com.hrm.common.entity.SysRole;
import com.hrm.common.mapper.SysMenuMapper;
import com.hrm.common.mapper.SysRoleMapper;
import com.hrm.common.mapper.SysRoleMenuMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
public class InitMenuRunner implements CommandLineRunner {

    private final SysMenuMapper sysMenuMapper;
    private final SysRoleMapper sysRoleMapper;
    private final SysRoleMenuMapper sysRoleMenuMapper;

    public InitMenuRunner(SysMenuMapper sysMenuMapper, SysRoleMapper sysRoleMapper, SysRoleMenuMapper sysRoleMenuMapper) {
        this.sysMenuMapper = sysMenuMapper;
        this.sysRoleMapper = sysRoleMapper;
        this.sysRoleMenuMapper = sysRoleMenuMapper;
    }

    @Override
    public void run(String... args) {
        try {
            initTripReimburseMenu();
        } catch (Exception e) {
            log.warn("[InitMenuRunner] 菜单初始化跳过：{}", e.getMessage());
        }
    }

    private void initTripReimburseMenu() {
        List<SysMenu> allMenus = sysMenuMapper.selectAll();
        SysMenu myApprovalParent = null;
        for (SysMenu m : allMenus) {
            if ("我的审批".equals(m.getMenuName())) {
                myApprovalParent = m;
                break;
            }
        }
        if (myApprovalParent == null) {
            log.info("[InitMenuRunner] 未找到'我的审批'目录，跳过报销菜单初始化");
            return;
        }

        Long parentId = myApprovalParent.getId();
        SysMenu tripApproval = sysMenuMapper.selectByNameAndParent("出差申请", parentId);
        if (tripApproval == null) {
            log.info("[InitMenuRunner] 未找到'出差申请'子菜单，跳过报销菜单初始化");
            return;
        }

        int targetSort = (tripApproval.getSort() != null ? tripApproval.getSort() : 0) + 1;

        SysMenu existing = sysMenuMapper.selectByNameAndParent("出差报销", parentId);
        Long menuId;
        if (existing != null) {
            menuId = existing.getId();
            log.info("[InitMenuRunner] '出差报销'菜单已存在 (id={})，位于'我的审批'下", menuId);
        } else {
            SysMenu menu = new SysMenu();
            menu.setParentId(parentId);
            menu.setMenuName("出差报销");
            menu.setMenuType(1);
            menu.setPath("/admin/tripReimburse");
            menu.setComponent(null);
            menu.setPerms("approval:tripReimburse");
            menu.setIcon(null);
            menu.setSort(targetSort);
            menu.setVisible(1);
            menu.setStatus(1);
            sysMenuMapper.insert(menu);
            menuId = menu.getId();
            log.info("[InitMenuRunner] 新增'出差报销'菜单成功 (id={}, sort={}, parent={})", menuId, targetSort, parentId);
        }

        grantRoleMenu("admin", menuId);
        grantRoleMenu("hr", menuId);
        grantRoleMenu("leader", menuId);
    }

    private void grantRoleMenu(String roleKey, Long menuId) {
        try {
            SysRole role = sysRoleMapper.selectByRoleKey(roleKey);
            if (role == null) return;
            if (sysRoleMenuMapper.existsByRoleAndMenu(role.getId(), menuId)) {
                log.info("[InitMenuRunner] 角色 {} 已拥有菜单 {} 权限", roleKey, menuId);
                return;
            }
            sysRoleMenuMapper.insertSingle(role.getId(), menuId);
            log.info("[InitMenuRunner] 已授予角色 {} 菜单 {} 权限", roleKey, menuId);
        } catch (Exception e) {
            log.warn("[InitMenuRunner] 授予角色 {} 权限失败：{}", roleKey, e.getMessage());
        }
    }
}