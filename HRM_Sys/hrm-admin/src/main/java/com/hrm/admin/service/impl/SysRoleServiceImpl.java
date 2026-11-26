package com.hrm.admin.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.hrm.admin.service.SysRoleService;
import com.hrm.common.entity.SysMenu;
import com.hrm.common.entity.SysRole;
import com.hrm.common.entity.SysUserRole;
import com.hrm.common.exception.ErrorCodeEnum;
import com.hrm.common.mapper.SysMenuMapper;
import com.hrm.common.mapper.SysRoleMapper;
import com.hrm.common.mapper.SysRoleMenuMapper;
import com.hrm.common.mapper.SysUserRoleMapper;
import com.hrm.common.utils.AssertUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
    private final SysUserRoleMapper sysUserRoleMapper;

    public SysRoleServiceImpl(SysRoleMapper sysRoleMapper,
                              SysMenuMapper sysMenuMapper,
                              SysRoleMenuMapper sysRoleMenuMapper,
                              SysUserRoleMapper sysUserRoleMapper) {
        this.sysRoleMapper = sysRoleMapper;
        this.sysMenuMapper = sysMenuMapper;
        this.sysRoleMenuMapper = sysRoleMenuMapper;
        this.sysUserRoleMapper = sysUserRoleMapper;
    }

    @Override
    public PageInfo<SysRole> pageRoles(int pageNum, int pageSize, String roleName, String roleKey, Integer status) {
        PageHelper.startPage(pageNum, pageSize);
        List<SysRole> list = sysRoleMapper.selectList(roleName, roleKey, status);
        return new PageInfo<>(list);
    }

    @Override
    public List<SysRole> listRoles() {
        return sysRoleMapper.selectAll();
    }

    @Override
    public SysRole getById(Long id) {
        SysRole role = sysRoleMapper.selectById(id);
        AssertUtil.throwTf(role == null, ErrorCodeEnum.ROLE_NOT_FOUND);
        return role;
    }

    @Override
    @Transactional
    public void add(SysRole sysRole) {
        SysRole exist = sysRoleMapper.selectByRoleKey(sysRole.getRoleKey());
        AssertUtil.throwTf(exist != null, ErrorCodeEnum.ROLE_KEY_EXISTS);
        if (sysRole.getStatus() == null) {
            sysRole.setStatus(1);
        }
        if (sysRole.getSort() == null) {
            sysRole.setSort(0);
        }
        sysRoleMapper.insert(sysRole);
    }

    @Override
    @Transactional
    public void update(SysRole sysRole) {
        SysRole exist = sysRoleMapper.selectById(sysRole.getId());
        AssertUtil.throwTf(exist == null, ErrorCodeEnum.ROLE_NOT_FOUND);

        if (sysRole.getRoleKey() != null && !sysRole.getRoleKey().equals(exist.getRoleKey())) {
            SysRole sameKey = sysRoleMapper.selectByRoleKey(sysRole.getRoleKey());
            AssertUtil.throwTf(sameKey != null, ErrorCodeEnum.ROLE_KEY_EXISTS);
        }
        sysRoleMapper.update(sysRole);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        SysRole exist = sysRoleMapper.selectById(id);
        AssertUtil.throwTf(exist == null, ErrorCodeEnum.ROLE_NOT_FOUND);

        sysRoleMenuMapper.deleteByRoleId(id);
        sysRoleMapper.softDeleteById(id);
    }

    @Override
    public List<Long> getMenuIdsByRoleId(Long roleId) {
        SysRole role = sysRoleMapper.selectById(roleId);
        AssertUtil.throwTf(role == null, ErrorCodeEnum.ROLE_NOT_FOUND);
        return sysRoleMenuMapper.selectMenuIdsByRoleId(roleId);
    }

    @Override
    @Transactional
    public void bindMenu(Long roleId, List<Long> menuIds) {
        SysRole role = sysRoleMapper.selectById(roleId);
        AssertUtil.throwTf(role == null, ErrorCodeEnum.ROLE_NOT_FOUND);

        sysRoleMenuMapper.deleteByRoleId(roleId);
        if (menuIds != null && !menuIds.isEmpty()) {
            sysRoleMenuMapper.batchInsert(roleId, menuIds);
        }
    }

    @Override
    public List<SysMenu> getMenuTreeByUserId(Long userId) {
        List<SysRole> roles = sysRoleMapper.selectByUserId(userId);
        if (roles == null || roles.isEmpty()) {
            return new ArrayList<>();
        }

        List<Long> roleIds = roles.stream().map(SysRole::getId).collect(Collectors.toList());
        List<Long> menuIds = sysRoleMenuMapper.selectMenuIdsByRoleIds(roleIds);

        List<SysMenu> allMenus = sysMenuMapper.selectAll();

        Map<Long, SysMenu> allMap = new HashMap<>();
        for (SysMenu m : allMenus) {
            allMap.put(m.getId(), m);
        }

        Map<Long, List<Long>> childrenMap = new HashMap<>();
        for (SysMenu m : allMenus) {
            Long pid = m.getParentId();
            if (pid != null && pid != 0L) {
                childrenMap.computeIfAbsent(pid, k -> new ArrayList<>()).add(m.getId());
            }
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
            collectDescendants(mid, childrenMap, neededIds);
        }

        List<SysMenu> visibleMenus = allMenus.stream()
                .filter(m -> neededIds.contains(m.getId()))
                .filter(m -> m.getMenuType() != 2 || (m.getPath() != null && !m.getPath().isBlank()))
                .collect(Collectors.toList());

        return buildMenuTree(visibleMenus);
    }

    private void collectDescendants(Long id, Map<Long, List<Long>> childrenMap, Set<Long> neededIds) {
        List<Long> children = childrenMap.get(id);
        if (children == null) return;
        for (Long childId : children) {
            if (neededIds.add(childId)) {
                collectDescendants(childId, childrenMap, neededIds);
            }
        }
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