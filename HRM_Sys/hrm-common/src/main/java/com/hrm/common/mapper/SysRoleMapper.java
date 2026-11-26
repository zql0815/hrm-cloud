package com.hrm.common.mapper;

import com.hrm.common.entity.SysRole;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SysRoleMapper {

    SysRole selectById(Long id);

    SysRole selectByRoleKey(@Param("roleKey") String roleKey);

    List<SysRole> selectAll();

    List<SysRole> selectByUserId(@Param("userId") Long userId);

    List<SysRole> selectList(@Param("roleName") String roleName,
                             @Param("roleKey") String roleKey,
                             @Param("status") Integer status);

    void insert(SysRole sysRole);

    void update(SysRole sysRole);

    void softDeleteById(Long id);
}