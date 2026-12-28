package com.hrm.admin.util;

import com.hrm.common.config.GlobalConstant;
import com.hrm.common.entity.SysDept;
import com.hrm.common.entity.SysRole;
import com.hrm.common.entity.SysUser;
import com.hrm.common.mapper.SysDeptMapper;
import com.hrm.common.mapper.SysRoleMapper;
import com.hrm.common.mapper.SysUserMapper;
import com.hrm.common.mapper.SysUserRoleMapper;
import com.hrm.common.utils.JwtTemplate;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class AdminDataScope {

    private final JwtTemplate jwtTemplate;
    private final SysUserMapper userMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysRoleMapper roleMapper;
    private final SysDeptMapper deptMapper;

    public AdminDataScope(JwtTemplate jwtTemplate, SysUserMapper userMapper,
                          SysUserRoleMapper userRoleMapper, SysRoleMapper roleMapper,
                          SysDeptMapper deptMapper) {
        this.jwtTemplate = jwtTemplate;
        this.userMapper = userMapper;
        this.userRoleMapper = userRoleMapper;
        this.roleMapper = roleMapper;
        this.deptMapper = deptMapper;
    }

    public Long currentUserId(String token) {
        if (token == null || token.isBlank()) return null;
        try {
            Map<String, Object> payload = jwtTemplate.parseToken(token);
            Object id = payload.get(GlobalConstant.USER_ID);
            if (id instanceof Number) return ((Number) id).longValue();
            if (id != null) return Long.valueOf(id.toString());
        } catch (Exception ignored) {}
        return null;
    }

    /** 一次联表查询拿到用户的全部 role_key（小写），替代原先 roleIds + 逐条 roleById 的多次查询 */
    private Set<String> roleKeysOf(Long userId) {
        Set<String> keys = new HashSet<>();
        if (userId == null) return keys;
        List<String> list = userRoleMapper.selectRoleKeysByUserId(userId);
        if (list != null) {
            for (String k : list) {
                if (k != null) keys.add(k.trim().toLowerCase());
            }
        }
        return keys;
    }

    private boolean hasAdminOrHr(Set<String> roleKeys) {
        return roleKeys.contains(GlobalConstant.ROLE_KEY_ADMIN.toLowerCase())
                || roleKeys.contains(GlobalConstant.ROLE_KEY_HR.toLowerCase());
    }

    public boolean isAdminOrHr(Long userId) {
        return hasAdminOrHr(roleKeysOf(userId));
    }

    public boolean isLeader(Long userId) {
        return roleKeysOf(userId).contains(GlobalConstant.ROLE_KEY_LEADER.toLowerCase());
    }

    public <T> List<T> filter(String token, List<T> all, Function<T, Long> extractUserId) {
        Long currentUserId = currentUserId(token);
        if (currentUserId == null) return new ArrayList<>();

        Set<String> roleKeys = roleKeysOf(currentUserId);
        if (hasAdminOrHr(roleKeys)) {
            return new ArrayList<>(all);
        }

        Set<Long> allowedUserIds;

        if (roleKeys.contains(GlobalConstant.ROLE_KEY_LEADER.toLowerCase())) {
            allowedUserIds = collectDeptUserIds(currentUserId);
        } else {
            allowedUserIds = new HashSet<>();
            allowedUserIds.add(currentUserId);
        }

        Set<Long> finalAllowed = allowedUserIds;
        return all.stream()
                .filter(item -> {
                    Long uid = extractUserId.apply(item);
                    return uid != null && finalAllowed.contains(uid);
                })
                .collect(Collectors.toList());
    }

    public <T> List<T> filterApprovalList(String token, List<T> all,
                                           Function<T, Long> extractUserId,
                                           Function<T, Long> extractAuditorId,
                                           Function<T, String> extractAuditStatus) {
        Long currentUserId = currentUserId(token);
        if (currentUserId == null) return new ArrayList<>();

        Set<String> roleKeys = roleKeysOf(currentUserId);
        boolean isAdminOrHr = hasAdminOrHr(roleKeys);

        // 非管理员/人事：已办结记录按部门数据范围过滤；待审批记录只要当前审批人是自己就可见，
        // 与 pendingCount（按 current_auditor_id 统计待办角标）保持同一口径，避免「角标有数但列表看不到」。
        Set<Long> allowedUserIds = null;
        if (!isAdminOrHr) {
            if (roleKeys.contains(GlobalConstant.ROLE_KEY_LEADER.toLowerCase())) {
                allowedUserIds = collectDeptUserIds(currentUserId);
            } else {
                allowedUserIds = new HashSet<>();
                allowedUserIds.add(currentUserId);
            }
        }
        final Set<Long> scopeUserIds = allowedUserIds;

        return all.stream()
                .filter(item -> {
                    String status = extractAuditStatus.apply(item);
                    boolean isPending = false;
                    if (status != null) {
                        String s = status.trim().toLowerCase();
                        isPending = s.contains("pending") || s.contains("待审批") || s.equals("");
                    }
                    if (isPending) {
                        if (isAdminOrHr) return true;
                        Long auditorId = extractAuditorId.apply(item);
                        return auditorId != null && auditorId.equals(currentUserId);
                    }
                    if (isAdminOrHr) return true;
                    Long uid = extractUserId.apply(item);
                    return uid != null && scopeUserIds.contains(uid);
                })
                .collect(Collectors.toList());
    }

    public Long getUserDeptId(Long userId) {
        if (userId == null) return null;
        SysUser user = userMapper.selectById(userId.intValue());
        return user == null ? null : user.getDeptId();
    }

    /**
     * 部门主管可管辖的部门范围（本部门 + 所有子部门）；非主管返回空集合。
     */
    public Set<Long> collectManagedDeptIds(Long userId) {
        Set<Long> deptIds = new HashSet<>();
        if (userId == null) return deptIds;
        Long deptId = getUserDeptId(userId);
        if (deptId == null) return deptIds;
        deptIds.add(deptId);
        collectSubDeptIds(deptId, deptIds);
        return deptIds;
    }

    private Set<Long> collectDeptUserIds(Long leaderUserId) {
        Set<Long> userIds = new HashSet<>();
        // 一次查全部用户的 id+部门（不含头像等大字段），替代 leader selectById + 逐部门 selectList
        List<SysUser> allUsers = userMapper.selectIdAndDeptId();
        Long leaderDeptId = null;
        if (allUsers != null) {
            for (SysUser u : allUsers) {
                if (u.getId() != null && u.getId().longValue() == leaderUserId.longValue()) {
                    leaderDeptId = u.getDeptId();
                    break;
                }
            }
        }
        if (leaderDeptId == null) {
            userIds.add(leaderUserId);
            return userIds;
        }

        Set<Long> deptIds = new HashSet<>();
        deptIds.add(leaderDeptId);
        collectSubDeptIds(leaderDeptId, deptIds);

        if (allUsers != null) {
            for (SysUser u : allUsers) {
                if (u.getId() != null && u.getDeptId() != null && deptIds.contains(u.getDeptId())) {
                    userIds.add(u.getId().longValue());
                }
            }
        }

        if (userIds.isEmpty()) {
            userIds.add(leaderUserId);
        }
        return userIds;
    }

    private void collectSubDeptIds(Long parentId, Set<Long> result) {
        // 一次查出全部部门（部门数量很少），内存 BFS 收集子孙部门，替代逐层递归查库
        List<SysDept> allDepts = deptMapper.selectAll();
        if (allDepts == null || allDepts.isEmpty()) return;
        java.util.ArrayDeque<Long> queue = new java.util.ArrayDeque<>();
        queue.add(parentId);
        while (!queue.isEmpty()) {
            Long cur = queue.poll();
            for (SysDept d : allDepts) {
                if (d.getParentId() != null && d.getParentId().equals(cur)
                        && d.getId() != null && result.add(d.getId())) {
                    queue.add(d.getId());
                }
            }
        }
    }
}