package com.hrm.common.mapper;

import com.hrm.common.entity.SysRole;
import com.hrm.common.entity.SysUserRole;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface SysUserRoleMapper {
    List<Long> selectRoleIdsByUserId(Long userId);
    void insert(SysUserRole sysUserRole);
}
