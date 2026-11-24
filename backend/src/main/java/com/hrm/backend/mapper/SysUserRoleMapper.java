package com.hrm.backend.mapper;

import com.hrm.backend.entity.SysRole;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface SysUserRoleMapper {
    List<Long> selectRoleIdsByUserId(Long userId);
}
