package com.hrm.admin.service.impl;

import com.hrm.admin.service.SysRoleService;
import com.hrm.common.entity.SysMenu;
import com.hrm.common.entity.SysRole;
import com.hrm.common.mapper.SysMenuMapper;
import com.hrm.common.mapper.SysRoleMapper;
import com.hrm.common.mapper.SysRoleMenuMapper;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class SysRoleServiceImpl implements SysRoleService {

    private final SysRoleMapper sysRoleMapper;
    private final SysMenuMapper sysMenuMapper;
    private final SysRoleMenuMapper sysRoleMenuMapper;

    public SysRoleServiceImpl(SysRoleMapper sysRoleMapper,
                              SysMenuMapper sysMenuMapper,
                              SysRoleMenuMapper sysRoleMenuMapper) {
        this.sysRoleMapper = sysRoleMapper;
        this.sysMenuMapper = sysMenuMapper;
        this.sysRoleMenuMapper = sysRoleMenuMapper;
    }

    @Override
    public List<SysRole> listRoles() {
        return sysRoleMapper.selectAll();
    }

    @Override
    public List<SysMenu> getMenuTreeByUserId(Long userId) {
        List<SysRole> roles = sysRoleMapper.selectByUserId(userId);
        if (roles == null || roles.isEmpty()) {
            return new ArrayList<>();
        }

        List<Long> roleIds = roles.stream().map(SysRole::getId).collect(Collectors.toList());
        List<Long> menuIds = sysRoleMenuMapper.selectMenuIdsByRoleIds(roleIds);
        Set<Long> menuIdSet = new HashSet<>(menuIds);

        List<SysMenu> allMenus = sysMenuMapper.selectAll();

        Map<Long, SysMenu> allMap = new HashMap<>();
        for (SysMenu m : allMenus) {
            allMap.put(m.getId(), m);
        }

        Set<Long> neededIds = new HashSet<>();
        for (Long mid : menuIds) {
            SysMenu m = allMap.get(mid);
            if (m == null) continue;
            neededIds.add(mid);
            Long pid = m.getParentId();
            while (pid != null && pid != 0L && neededIds.add(pid)) {
                SysMenu parent = allMap.get(pid);
                if (parent == null) break;
                pid = parent.getParentId();
            }
        }

        List<SysMenu> visibleMenus = allMenus.stream()
                .filter(m -> neededIds.contains(m.getId()))
                .filter(m -> m.getMenuType() != 2 || (m.getPath() != null && !m.getPath().isBlank()))
                .collect(Collectors.toList());

        return buildMenuTree(visibleMenus);
    }

    private List<SysMenu> buildMenuTree(List<SysMenu> menus) {
        Map<Long, SysMenu> map = new HashMap<>();
        for (SysMenu m : menus) {
            m.setChildren(new ArrayList<>());
            map.put(m.getId(), m);
        }

        List<SysMenu> roots = new ArrayList<>();
        for (SysMenu m : menus) {
            if (m.getParentId() == null || m.getParentId() == 0L || !map.containsKey(m.getParentId())) {
                roots.add(m);
            } else {
                map.get(m.getParentId()).getChildren().add(m);
            }
        }

        sortMenuTree(roots);
        return roots;
    }

    private void sortMenuTree(List<SysMenu> list) {
        list.sort((a, b) -> Integer.compare(
                a.getSort() != null ? a.getSort() : 0,
                b.getSort() != null ? b.getSort() : 0));
        for (SysMenu m : list) {
            if (m.getChildren() != null && !m.getChildren().isEmpty()) {
                sortMenuTree(m.getChildren());
            }
        }
    }
}