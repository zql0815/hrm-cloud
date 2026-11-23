package com.hrm.backend.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class SysFile {
    private Integer id;//文件id
    private String fileName;//文件名称
    private String fileUrl;//文件访问路径
    private Integer fileSize;//文件大小（字节）
    private String fileType;//文件类型
    private Integer uploadUserId;//上传用户id
    private LocalDateTime createTime;//创建时间
}
