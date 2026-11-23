package com.hrm.backend.mapper;

import com.hrm.backend.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SysUserMapper {
    void insert(SysUser sysUser);
}