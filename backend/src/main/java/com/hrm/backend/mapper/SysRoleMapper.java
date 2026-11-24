package com.hrm.backend.mapper;

import com.hrm.backend.entity.SysRole;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SysRoleMapper {
    SysRole selectById(Long id);
}
