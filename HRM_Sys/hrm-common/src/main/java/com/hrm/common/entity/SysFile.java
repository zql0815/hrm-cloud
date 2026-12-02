package com.hrm.common.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
//文件信息表
public class SysFile {
    private Long id;
    //'原始文件名'
    private String fileName;
    //'文件URL'
    private String fileUrl;
    //'文件大小'
    private Long fileSize;
    //'文件类型'
    private String fileType;
    //'上传人ID'
    private Long uploadUserId;
    //'上传时间'
    private LocalDateTime createTime;
    //关联查询：上传人用户名
    private String uploadUsername;
}