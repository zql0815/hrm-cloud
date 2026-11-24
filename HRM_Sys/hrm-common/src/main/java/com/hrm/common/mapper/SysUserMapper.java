package com.hrm.common.mapper;

import com.hrm.common.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface SysUserMapper {
    List<SysUser> selectAll();
    void insert(SysUser sysUser);
    SysUser selectByUsername(String username);

}