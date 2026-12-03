package com.hrm.common.mapper;

import com.hrm.common.entity.ApprovalFlowRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ApprovalFlowRecordMapper {

    int insert(ApprovalFlowRecord record);

    List<ApprovalFlowRecord> selectByApply(@Param("applyType") String applyType,
                                           @Param("applyId") Long applyId);

    List<ApprovalFlowRecord> selectByAuditor(@Param("auditorId") Long auditorId);
}