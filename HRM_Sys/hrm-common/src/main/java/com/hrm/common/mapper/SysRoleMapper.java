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
}