package com.hrm.common.mapper;

import com.hrm.common.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

@Mapper
public interface SysUserMapper {
    SysUser selectByEmail(@Param("email") String email);

    List<SysUser> selectList(@Param("username") String username,
                             @Param("realName") String realName,
                             @Param("phone") String phone,
                             @Param("status") Integer status,
                             @Param("empNo") String empNo,
                             @Param("deptId") Long deptId,
                             @Param("hireDateStart") String hireDateStart,
                             @Param("hireDateEnd") String hireDateEnd,
                             @Param("excludeUserId") Integer excludeUserId,
                             @Param("hideRoleKeys") List<String> hideRoleKeys);

    /** 全量 id + 姓名，供审批等页面显示人名，不受登录人可见范围限制 */
    List<SysUser> selectBrief();

    SysUser selectById(@Param("id") Integer id);

    SysUser selectByUsername(@Param("username") String username);

    SysUser selectByEmpNo(@Param("empNo") String empNo);

    Integer selectMaxEmpSeq();

    void insert(SysUser sysUser);

    void updateById(SysUser sysUser);

    void softDeleteById(@Param("id") Integer id);

    Long countByDeptIds(@Param("deptIds") Set<Long> deptIds);

    List<Long> selectAllIds();

    /** 只查 id + 部门 id，供数据范围过滤使用，避免查出头像等大字段 */
    List<SysUser> selectIdAndDeptId();

    int countByPostId(@Param("postId") Long postId);

    List<SysUser> selectByPostId(@Param("postId") Long postId);

    List<SysUser> selectLeaderCandidates();

    Long countManagerById(@Param("userId") Long userId);
}