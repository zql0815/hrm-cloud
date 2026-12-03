package com.hrm.common.mapper;

import com.hrm.common.entity.SysRole;
import com.hrm.common.entity.SysUserRole;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SysUserRoleMapper {
    List<Long> selectRoleIdsByUserId(Long userId);
    void insert(SysUserRole sysUserRole);
    void deleteByUserId(@Param("userId") Long userId);
    void batchInsert(@Param("userId") Long userId, @Param("roleIds") List<Long> roleIds);

    List<Long> selectUserIdsByRoleId(@Param("roleId") Long roleId);
}