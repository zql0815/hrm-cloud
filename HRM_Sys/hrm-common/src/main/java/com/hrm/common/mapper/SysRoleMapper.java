package com.hrm.common.mapper;

import com.hrm.common.entity.SysRole;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SysRoleMapper {
    SysRole selectById(Long id);
}
