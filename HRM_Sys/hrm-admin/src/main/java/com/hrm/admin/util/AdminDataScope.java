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

    public boolean isAdminOrHr(Long userId) {
        if (userId == null) return false;
        List<Long> roleIds = userRoleMapper.selectRoleIdsByUserId(userId);
        if (roleIds == null || roleIds.isEmpty()) return false;
        for (Long roleId : roleIds) {
            SysRole role = roleMapper.selectById(roleId);
            if (role != null && role.getRoleKey() != null) {
                String k = role.getRoleKey().toLowerCase();
                if (GlobalConstant.ROLE_KEY_ADMIN.equalsIgnoreCase(k)
                        || GlobalConstant.ROLE_KEY_HR.equalsIgnoreCase(k)) {
                    return true;
                }
            }
        }
        return false;
    }

    public boolean isLeader(Long userId) {
        if (userId == null) return false;
        List<Long> roleIds = userRoleMapper.selectRoleIdsByUserId(userId);
        if (roleIds == null || roleIds.isEmpty()) return false;
        for (Long roleId : roleIds) {
            SysRole role = roleMapper.selectById(roleId);
            if (role != null && GlobalConstant.ROLE_KEY_LEADER.equalsIgnoreCase(role.getRoleKey())) {
                return true;
            }
        }
        return false;
    }

    public <T> List<T> filter(String token, List<T> all, Function<T, Long> extractUserId) {
        Long currentUserId = currentUserId(token);
        if (currentUserId == null) return new ArrayList<>();

        if (isAdminOrHr(currentUserId)) {
            return new ArrayList<>(all);
        }

        Set<Long> allowedUserIds;

        if (isLeader(currentUserId)) {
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

        boolean isAdminOrHr = isAdminOrHr(currentUserId);

        // 非管理员/人事：已办结记录按部门数据范围过滤；待审批记录只要当前审批人是自己就可见，
        // 与 pendingCount（按 current_auditor_id 统计待办角标）保持同一口径，避免「角标有数但列表看不到」。
        Set<Long> allowedUserIds = null;
        if (!isAdminOrHr) {
            if (isLeader(currentUserId)) {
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
        SysUser leader = userMapper.selectById(leaderUserId.intValue());
        if (leader == null || leader.getDeptId() == null) {
            userIds.add(leaderUserId);
            return userIds;
        }

        Set<Long> deptIds = new HashSet<>();
        deptIds.add(leader.getDeptId());
        collectSubDeptIds(leader.getDeptId(), deptIds);

        for (Long deptId : deptIds) {
            List<SysUser> deptUsers = userMapper.selectList(null, null, null, null, null, deptId, null, null, null, null);
            if (deptUsers != null) {
                for (SysUser u : deptUsers) {
                    if (u.getId() != null) userIds.add(u.getId().longValue());
                }
            }
        }

        if (userIds.isEmpty()) {
            userIds.add(leaderUserId);
        }
        return userIds;
    }

    private void collectSubDeptIds(Long parentId, Set<Long> result) {
        List<SysDept> subs = deptMapper.selectByParentId(parentId);
        if (subs == null) return;
        for (SysDept sub : subs) {
            if (sub.getId() != null && result.add(sub.getId())) {
                collectSubDeptIds(sub.getId(), result);
            }
        }
    }
}