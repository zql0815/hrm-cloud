package com.hrm.common.mapper;

import com.hrm.common.entity.SysRoleMenu;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SysRoleMenuMapper {

    List<Long> selectMenuIdsByRoleId(@Param("roleId") Long roleId);

    List<Long> selectMenuIdsByRoleIds(@Param("roleIds") List<Long> roleIds);

    void deleteByRoleId(@Param("roleId") Long roleId);

    void batchInsert(@Param("roleId") Long roleId, @Param("menuIds") List<Long> menuIds);

    void insertSingle(@Param("roleId") Long roleId, @Param("menuId") Long menuId);

    boolean existsByRoleAndMenu(@Param("roleId") Long roleId, @Param("menuId") Long menuId);
}