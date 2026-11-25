package com.hrm.common.mapper;

import com.hrm.common.entity.SysMenu;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SysMenuMapper {

    SysMenu selectById(Long id);

    List<SysMenu> selectAll();

    List<SysMenu> selectByIds(@Param("ids") List<Long> ids);
}