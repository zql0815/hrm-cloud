package com.hrm.admin.controller;

import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.SysMenu;
import com.hrm.common.mapper.SysMenuMapper;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/system/menu")
public class SysMenuController {

    private final SysMenuMapper sysMenuMapper;

    public SysMenuController(SysMenuMapper sysMenuMapper) {
        this.sysMenuMapper = sysMenuMapper;
    }

    @GetMapping("/list")
    public ResponseResult<List<SysMenu>> list() {
        List<SysMenu> all = sysMenuMapper.selectAll();
        return ResponseResult.success(buildMenuTree(all));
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