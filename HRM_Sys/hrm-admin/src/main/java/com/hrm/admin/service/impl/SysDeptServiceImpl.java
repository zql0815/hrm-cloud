package com.hrm.admin.service.impl;

import com.hrm.admin.service.SysDeptService;
import com.hrm.common.entity.SysDept;
import com.hrm.common.exception.BusinessException;
import com.hrm.common.exception.ErrorCodeEnum;
import com.hrm.common.mapper.SysDeptMapper;
import com.hrm.common.mapper.SysUserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class SysDeptServiceImpl implements SysDeptService {

    private final SysDeptMapper sysDeptMapper;
    private final SysUserMapper sysUserMapper;

    public SysDeptServiceImpl(SysDeptMapper sysDeptMapper, SysUserMapper sysUserMapper) {
        this.sysDeptMapper = sysDeptMapper;
        this.sysUserMapper = sysUserMapper;
    }

    @Override
    public List<SysDept> list() {
        return sysDeptMapper.selectAll();
    }

    @Override
    public List<SysDept> tree() {
        List<SysDept> all = sysDeptMapper.selectAll();
        return buildTree(all);
    }

    @Override
    public SysDept getById(Long id) {
        SysDept dept = sysDeptMapper.selectById(id);
        if (dept == null) {
            throw new BusinessException(ErrorCodeEnum.DATA_NOT_EXIST);
        }
        return dept;
    }

    @Override
    @Transactional
    public void add(SysDept dept) {
        if (dept.getParentId() == null) {
            dept.setParentId(0L);
        }

        SysDept exist = sysDeptMapper.selectByName(dept.getDeptName());
        if (exist != null) {
            throw new BusinessException(ErrorCodeEnum.DEPT_NAME_EXIST);
        }

        if (dept.getParentId() != 0L) {
            SysDept parent = sysDeptMapper.selectById(dept.getParentId());
            if (parent == null) {
                throw new BusinessException(ErrorCodeEnum.DATA_NOT_EXIST, "父部门不存在");
            }
        }

        Integer nextSort = sysDeptMapper.selectByParentId(dept.getParentId()).size();
        dept.setSort(nextSort);

        sysDeptMapper.insert(dept);
    }

    @Override
    @Transactional
    public void update(SysDept dept) {
        SysDept db = sysDeptMapper.selectById(dept.getId());
        if (db == null) {
            throw new BusinessException(ErrorCodeEnum.DATA_NOT_EXIST);
        }

        if (dept.getDeptName() != null && !dept.getDeptName().equals(db.getDeptName())) {
            SysDept exist = sysDeptMapper.selectByName(dept.getDeptName());
            if (exist != null) {
                throw new BusinessException(ErrorCodeEnum.DEPT_NAME_EXIST);
            }
        }

        Long newParentId = dept.getParentId();
        if (newParentId != null && !newParentId.equals(db.getParentId())) {
            if (newParentId.equals(dept.getId())) {
                throw new BusinessException(ErrorCodeEnum.PARAM_ERROR, "不能把自己设为父部门");
            }
            Set<Long> descendantIds = collectDescendantIds(dept.getId());
            if (descendantIds.contains(newParentId)) {
                throw new BusinessException(ErrorCodeEnum.PARAM_ERROR, "不能移到自己的子孙部门下");
            }
            if (newParentId != 0L) {
                SysDept parent = sysDeptMapper.selectById(newParentId);
                if (parent == null) {
                    throw new BusinessException(ErrorCodeEnum.DATA_NOT_EXIST, "父部门不存在");
                }
            }
        }

        sysDeptMapper.update(dept);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        SysDept dept = sysDeptMapper.selectById(id);
        if (dept == null) {
            throw new BusinessException(ErrorCodeEnum.DATA_NOT_EXIST);
        }

        int subCount = sysDeptMapper.countSubDepts(id);
        if (subCount > 0) {
            throw new BusinessException(ErrorCodeEnum.DEPT_HAS_CHILD);
        }

        Set<Long> selfAndDescendants = new HashSet<>();
        selfAndDescendants.add(id);
        selfAndDescendants.addAll(collectDescendantIds(id));

        Long userCount = sysUserMapper.countByDeptIds(selfAndDescendants);
        if (userCount > 0) {
            throw new BusinessException(ErrorCodeEnum.DEPT_HAS_USER);
        }

        sysDeptMapper.softDelete(id);
    }

    private Set<Long> collectDescendantIds(Long id) {
        Set<Long> result = new HashSet<>();
        List<SysDept> all = sysDeptMapper.selectAll();
        Map<Long, List<Long>> parentMap = new HashMap<>();
        for (SysDept d : all) {
            parentMap.computeIfAbsent(d.getParentId(), k -> new ArrayList<>()).add(d.getId());
        }
        dfsCollect(id, parentMap, result);
        return result;
    }

    private void dfsCollect(Long current, Map<Long, List<Long>> parentMap, Set<Long> result) {
        List<Long> children = parentMap.get(current);
        if (children == null) return;
        for (Long c : children) {
            if (result.add(c)) {
                dfsCollect(c, parentMap, result);
            }
        }
    }

    private List<SysDept> buildTree(List<SysDept> all) {
        Map<Long, SysDept> map = new HashMap<>();
        for (SysDept d : all) {
            d.setChildren(new ArrayList<>());
            map.put(d.getId(), d);
        }

        List<SysDept> roots = new ArrayList<>();
        for (SysDept d : all) {
            if (d.getParentId() == null || d.getParentId() == 0L || !map.containsKey(d.getParentId())) {
                roots.add(d);
            } else {
                map.get(d.getParentId()).getChildren().add(d);
            }
        }
        sortRecursive(roots);
        return roots;
    }

    private void sortRecursive(List<SysDept> list) {
        list.sort((a, b) -> Integer.compare(
                a.getSort() != null ? a.getSort() : 0,
                b.getSort() != null ? b.getSort() : 0));
        for (SysDept d : list) {
            if (d.getChildren() != null && !d.getChildren().isEmpty()) {
                sortRecursive(d.getChildren());
            }
        }
    }
}