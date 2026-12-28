package com.hrm.common.mapper;

import com.hrm.common.entity.LeaveApply;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface LeaveApplyMapper {
    void update(LeaveApply leaveApply);

    List<LeaveApply> selectAll();

    /** 列表专用：不查 medical_cert_url（诊断证明可能是几百 KB 的 base64），查看详情时再按 id 查 */
    List<LeaveApply> selectAllBrief();

    void insert(LeaveApply leaveApply);

    void deleteById(@Param("id") Integer id);

    LeaveApply selectById(@Param("id") Integer id);

    LeaveApply selectApprovedByUserAndDate(Long userId, LocalDate date);

    List<LeaveApply> selectOverlapByUserAndRange(@Param("userId") Integer userId,
                                                  @Param("startTime") java.time.LocalDateTime startTime,
                                                  @Param("endTime") java.time.LocalDateTime endTime,
                                                  @Param("excludeId") Integer excludeId);
}